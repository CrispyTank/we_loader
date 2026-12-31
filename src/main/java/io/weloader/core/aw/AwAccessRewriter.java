package io.weloader.core.aw;

import io.weloader.core.aw.AwRewriteAction.Kind;
import io.weloader.core.aw.AccessWidenerEntry.TargetType;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 访问加宽 ASM 改写器（离线合成目标可验）。
 *
 * <p>按 {@link AwRewriteAction} 把字段/方法/类的访问标志做可见性提升或限制剥离，并对
 * {@link Kind#RENAME_MEMBER} 动作做成员改名：</p>
 * <ul>
 *   <li>{@code accessible}：成员/类提升为 {@code public}，清除 private/protected；</li>
 *   <li>{@code extendable}：剥离 {@code final}（类可继承、方法可重写），并提升 public；</li>
 *   <li>{@code mutable}：剥离字段 {@code final}，允许写入；</li>
 *   <li>{@code rename}：声明字段/方法改名；同类内对该成员的 FIELD/METHOD 指令引用同步改名，
 *       描述符保持不变。</li>
 * </ul>
 *
 * <p>改名限制（本轮边界）：</p>
 * <ul>
 *   <li>跨类引用（指令 owner 为别的类）本轮不改，保持原名；跨类重写需要完整引用图与
 *       映射联调，标 {@code BLOCKED-on-real-MC}，不在无头环境伪造；</li>
 *   <li>桥接方法、lambda 内部类、接口默认方法上的同名引用未单独追踪；</li>
 *   <li>真实 MC 类的访问符/改名兼容性仍依赖真实类结构与官方映射，离线合成类回读验证。</li>
 * </ul>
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
        RewriteVisitor visitor = new RewriteVisitor(Opcodes.ASM9, writer, actions);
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

    /** 改名索引键：成员原名 + 描述符。 */
    private record RenameKey(String name, String descriptor) {
    }

    /** 访问标志 + 改名改写访客。 */
    private static final class RewriteVisitor extends ClassVisitor {

        private final List<AwRewriteAction> actions;
        private final Map<RenameKey, String> fieldRenames = new HashMap<>();
        private final Map<RenameKey, String> methodRenames = new HashMap<>();
        private String currentOwner;

        RewriteVisitor(int api, ClassVisitor downstream, List<AwRewriteAction> actions) {
            super(api, downstream);
            this.actions = actions;
            for (AwRewriteAction action : actions) {
                if (action.kind() != Kind.RENAME_MEMBER || action.newName() == null) {
                    continue;
                }
                RenameKey key = new RenameKey(action.memberName(), action.descriptor());
                if (action.target() == TargetType.FIELD) {
                    fieldRenames.put(key, action.newName());
                } else if (action.target() == TargetType.METHOD) {
                    methodRenames.put(key, action.newName());
                }
            }
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                          String superName, String[] interfaces) {
            this.currentOwner = name;
            int newAccess = access;
            for (AwRewriteAction action : actions) {
                if (action.target() == TargetType.CLASS) {
                    newAccess = applyFlags(action, newAccess);
                }
            }
            super.visit(version, newAccess, name, signature, superName, interfaces);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor,
                                       String signature, Object value) {
            int newAccess = access;
            String newName = name;
            for (AwRewriteAction action : actions) {
                if (action.target() == TargetType.FIELD
                        && Objects.equals(action.memberName(), name)
                        && Objects.equals(action.descriptor(), descriptor)) {
                    newAccess = applyFlags(action, newAccess);
                    if (action.kind() == Kind.RENAME_MEMBER && action.newName() != null) {
                        newName = action.newName();
                    }
                }
            }
            return super.visitField(newAccess, newName, descriptor, signature, value);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            int newAccess = access;
            String newName = name;
            for (AwRewriteAction action : actions) {
                if (action.target() == TargetType.METHOD
                        && Objects.equals(action.memberName(), name)
                        && Objects.equals(action.descriptor(), descriptor)) {
                    newAccess = applyFlags(action, newAccess);
                    if (action.kind() == Kind.RENAME_MEMBER && action.newName() != null) {
                        newName = action.newName();
                    }
                }
            }
            MethodVisitor mv = super.visitMethod(newAccess, newName, descriptor, signature, exceptions);
            return new BodyVisitor(mv);
        }

        /** 方法体指令：仅同步本类 owner 的成员引用；跨类 owner 保持原名。 */
        private final class BodyVisitor extends MethodVisitor {

            private BodyVisitor(MethodVisitor delegate) {
                super(Opcodes.ASM9, delegate);
            }

            @Override
            public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                String newName = name;
                if (Objects.equals(owner, currentOwner)) {
                    String renamed = fieldRenames.get(new RenameKey(name, descriptor));
                    if (renamed != null) {
                        newName = renamed;
                    }
                }
                super.visitFieldInsn(opcode, owner, newName, descriptor);
            }

            @Override
            public void visitMethodInsn(int opcode, String owner, String name,
                                        String descriptor, boolean isInterface) {
                String newName = name;
                if (Objects.equals(owner, currentOwner)) {
                    String renamed = methodRenames.get(new RenameKey(name, descriptor));
                    if (renamed != null) {
                        newName = renamed;
                    }
                }
                super.visitMethodInsn(opcode, owner, newName, descriptor, isInterface);
            }
        }
    }
}
