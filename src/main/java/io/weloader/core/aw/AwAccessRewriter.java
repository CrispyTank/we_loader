package io.weloader.core.aw;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.List;
import java.util.Objects;

/**
 * 访问加宽 ASM 访问符改写器（离线合成目标可验）。
 *
 * <p>按 {@link AwRewriteAction} 把字段/方法/类的访问标志做可见性提升或限制剥离：</p>
 * <ul>
 *   <li>{@code accessible}：成员/类提升为 {@code public}，清除 private/protected；</li>
 *   <li>{@code extendable}：剥离 {@code final}（类可继承、方法可重写），并提升 public；</li>
 *   <li>{@code mutable}：剥离字段 {@code final}，允许写入；</li>
 *   <li>{@code rename}：成员改名动作预留接缝，本层不做字节码改名。</li>
 * </ul>
 *
 * <p>边界口径：改写逻辑在合成类上离线可验；真实 MC 类的访问符改写是否兼容（父类可见性、
 * 桥接方法、接口默认方法）仍依赖真实 MC 类结构与官方映射，标 {@code BLOCKED-on-real-MC}，
 * 不在无头环境用真实 MC 类复核。</p>
 */
final class AwAccessRewriter {

    private AwAccessRewriter() {
    }

    /**
     * 应用一组改写动作到类字节。
     *
     * @param original 原始 class 字节
     * @param actions  命中该 owner 的改写动作（可空/空列表直通）
     * @return 改写后字节；无动作或无输入时返回原始字节
     */
    static byte[] apply(byte[] original, List<AwRewriteAction> actions) {
        if (original == null || original.length == 0 || actions == null || actions.isEmpty()) {
            return original;
        }
        ClassReader reader = new ClassReader(original);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        AccessFlagVisitor visitor = new AccessFlagVisitor(Opcodes.ASM9, writer, actions);
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }

    /** 提升为 public，清除 private/protected（保留 static/abstract 等其余标志）。 */
    private static int promoteToPublic(int access) {
        int a = access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED);
        return a | Opcodes.ACC_PUBLIC;
    }

    /** 剥离 final（保留其余标志）。 */
    private static int stripFinal(int access) {
        return access & ~Opcodes.ACC_FINAL;
    }

    /** 按动作种类计算类/成员新访问标志。 */
    private static int applyFlags(AwRewriteAction action, int access) {
        int result = access;
        switch (action.kind()) {
            case ADD_ACCESS -> result = promoteToPublic(result);
            case REMOVE_RESTRICTION -> result = promoteToPublic(stripFinal(result));
            case RENAME_MEMBER -> result = result;
        }
        return result;
    }

    /** 访问标志改写访客：按成员名+描述符命中后改写访问标志。 */
    private static final class AccessFlagVisitor extends ClassVisitor {

        private final List<AwRewriteAction> actions;

        AccessFlagVisitor(int api, ClassVisitor downstream, List<AwRewriteAction> actions) {
            super(api, downstream);
            this.actions = actions;
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                          String superName, String[] interfaces) {
            int newAccess = access;
            for (AwRewriteAction action : actions) {
                if (action.target() == AccessWidenerEntry.TargetType.CLASS) {
                    newAccess = applyFlags(action, newAccess);
                }
            }
            super.visit(version, newAccess, name, signature, superName, interfaces);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor,
                                       String signature, Object value) {
            int newAccess = access;
            for (AwRewriteAction action : actions) {
                if (action.target() == AccessWidenerEntry.TargetType.FIELD
                        && Objects.equals(action.memberName(), name)
                        && Objects.equals(action.descriptor(), descriptor)) {
                    newAccess = applyFlags(action, newAccess);
                }
            }
            return super.visitField(newAccess, name, descriptor, signature, value);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            int newAccess = access;
            for (AwRewriteAction action : actions) {
                if (action.target() == AccessWidenerEntry.TargetType.METHOD
                        && Objects.equals(action.memberName(), name)
                        && Objects.equals(action.descriptor(), descriptor)) {
                    newAccess = applyFlags(action, newAccess);
                }
            }
            return super.visitMethod(newAccess, name, descriptor, signature, exceptions);
        }
    }
}
