package io.weloader.core.mapping;

import io.weloader.classloader.ClassByteTransformer;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 模组字节码常量池 intermediary → obf 重写转换器（remap 任务 B 轨）。
 *
 * <p>在模组类被 {@code ModClassLoader.defineClass} 之前介入：用 ASM 访客遍历 class 字节，
 * 把常量池 / 描述符 / 指令中引用的 MC 类、字段、方法 intermediary 名重写成 obf 名；
 * 查不到的保留原名并留痕，不抛裸异常到加载主线程。</p>
 *
 * <p>覆盖触点：</p>
 * <ul>
 *   <li>类声明：superName、interfaces 数组经 {@link MappingRegistry#translateInternalName} 换算；</li>
 *   <li>字段声明：描述符经 {@link MappingRegistry#translateDescriptor}，字段名按
 *       「归属类 intermediary 内部名 + 翻译后描述符」走
 *       {@link MappingRegistry#fieldIntermediaryToObf} 查 obf 名；</li>
 *   <li>方法声明：描述符翻译，方法名走
 *       {@link MappingRegistry#methodIntermediaryToObf} 查 obf 名；</li>
 *   <li>方法体指令：{@code TYPE} 指令类型、{@code FIELD} 指令 owner/name/desc、
 *       {@code METHOD} 指令 owner/name/desc、{@code LDC} 字符串（仅当为内部名字符串时保守换算）。</li>
 * </ul>
 *
 * <p>边界：</p>
 * <ul>
 *   <li>注册表不可用（空模型 / 离线降级，{@code isAvailable()==false}）时直接返回原字节直通；</li>
 *   <li>模组自有包（{@code com/example/...} 等非 intermediary 名）与未命中成员保持原样；</li>
 *   <li>输入字节绝不原地修改：有改动返回新字节数组，无改动返回原数组；</li>
 *   <li>ASM 读取 / 访问抛错时 {@link Log#warn} 留痕并返回原字节，不向上抛裸异常；</li>
 *   <li>泛型签名（Signature）内对象引用、内部类表（inner-class）名、注解描述符已做名字换算；
 *       注解成员值（枚举 / 嵌套注解 / 数组内类名）、签名形参表边界与通配符上下界属 C 类缺口，
 *       本轮不换算，保持原文。</li>
 * </ul>
 *
 * <p>兼容性说明：真实 MC 类 / 真实映射 blob 未在本仓库内联验证，本转换器的真实 MC 适配
 * BLOCKED-on-real-MC；离线 harness 仅用合成 tiny v2 夹具与合成字节码验证换算链路。</p>
 */
public final class MappingRewriteTransformer implements ClassByteTransformer {

    /** 留痕记录：一次类 / 字段 / 方法 / 指令触点的换算结果。 */
    public record MemberTrace(String kind, String owner, String member, String descriptor,
                              boolean rewritten, String detail) {
    }

    private final MappingRegistry registry;
    private final List<MemberTrace> traces = Collections.synchronizedList(new ArrayList<>());

    /** 默认构造：走进程内单例 {@link MappingRegistry}。 */
    public MappingRewriteTransformer() {
        this(MappingRegistry.getInstance());
    }

    /**
     * 构造注入接缝（测试 / 装配位）。
     *
     * @param registry 映射注册表；null 回落单例
     */
    public MappingRewriteTransformer(MappingRegistry registry) {
        this.registry = registry == null ? MappingRegistry.getInstance() : registry;
    }

    @Override
    public byte[] transform(String internalName, byte[] original, ClassLoader loader) {
        if (original == null || original.length == 0) {
            return original;
        }
        if (registry == null || !registry.isAvailable()) {
            // 空模型 / 离线降级：直通，不产生改写留痕。
            return original;
        }
        try {
            ClassReader reader = new ClassReader(original);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            RewriteVisitor visitor = new RewriteVisitor(writer, internalName);
            reader.accept(visitor, 0);
            if (!visitor.isRewritten()) {
                // 无任何触点被改写：返回原字节，不构造新数组。
                return original;
            }
            return writer.toByteArray();
        } catch (Throwable t) {
            Log.warn("mapping 常量池重写失败，直通原始字节: " + t.getClass().getSimpleName()
                    + ": " + t.getMessage());
            return original;
        }
    }

    /**
     * @return 本次转换器累计的命中 / 未命中留痕不可变快照
     */
    public List<MemberTrace> getTraces() {
        synchronized (traces) {
            return new ArrayList<>(traces);
        }
    }

    /** @return 留痕总条数 */
    public int getTraceCount() {
        synchronized (traces) {
            return traces.size();
        }
    }

    /** @return 被成功改写（命中 obf 名）的留痕条数 */
    public int getRewrittenCount() {
        synchronized (traces) {
            int n = 0;
            for (MemberTrace trace : traces) {
                if (trace.rewritten()) {
                    n++;
                }
            }
            return n;
        }
    }

    // ------------------------------------------------------------------
    // ASM 访客
    // ------------------------------------------------------------------

    private final class RewriteVisitor extends ClassVisitor {

        private final String currentInternalName;
        private boolean rewritten;

        private RewriteVisitor(ClassWriter writer, String internalName) {
            super(Opcodes.ASM9, writer);
            this.currentInternalName = internalName;
        }

        private boolean isRewritten() {
            return rewritten;
        }

        private void markRewritten() {
            this.rewritten = true;
        }

        @Override
        public void visit(int version, int access, String name, String signature,
                          String superName, String[] interfaces) {
            String newSuper = translateInternal(superName);
            if (!Objects.equals(newSuper, superName)) {
                markRewritten();
                traces.add(new MemberTrace("CLASS", superName, name, null, true, "superName → " + newSuper));
            }
            String[] newInterfaces = interfaces;
            if (interfaces != null) {
                newInterfaces = interfaces.clone();
                for (int i = 0; i < interfaces.length; i++) {
                    String t = translateInternal(interfaces[i]);
                    if (!Objects.equals(t, interfaces[i])) {
                        markRewritten();
                        traces.add(new MemberTrace("CLASS", interfaces[i], name, null, true,
                                "interface → " + t));
                    }
                    newInterfaces[i] = t;
                }
            }
            super.visit(version, access, name, registry.translateSignature(signature),
                    newSuper, newInterfaces);
        }

        @Override
        public void visitInnerClass(String name, String outerName, String innerName, int access) {
            String newName = translateInternal(name);
            String newOuter = translateInternal(outerName);
            if (!Objects.equals(newName, name) || !Objects.equals(newOuter, outerName)) {
                markRewritten();
            }
            super.visitInnerClass(newName, newOuter, innerName, access);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            String newDesc = registry.translateDescriptor(descriptor);
            if (!Objects.equals(newDesc, descriptor)) {
                markRewritten();
            }
            return super.visitAnnotation(newDesc, visible);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor,
                                       String signature, Object value) {
            String newDesc = registry.translateDescriptor(descriptor);
            String newSignature = registry.translateSignature(signature);
            String newName = resolveMember("FIELD", currentInternalName, newDesc, name, true);
            if (!Objects.equals(newDesc, descriptor) || !Objects.equals(newName, name)) {
                markRewritten();
            }
            FieldVisitor fv = super.visitField(access, newName, newDesc, newSignature, value);
            return new FieldVisitor(Opcodes.ASM9, fv) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    String annDesc = registry.translateDescriptor(descriptor);
                    AnnotationVisitor av = super.visitAnnotation(annDesc, visible);
                    return av;
                }
            };
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            String newDesc = registry.translateDescriptor(descriptor);
            String newSignature = registry.translateSignature(signature);
            String newName = resolveMember("METHOD", currentInternalName, newDesc, name, false);
            if (!Objects.equals(newDesc, descriptor) || !Objects.equals(newName, name)) {
                markRewritten();
            }
            MethodVisitor mv = super.visitMethod(access, newName, newDesc, newSignature, exceptions);
            return new MethodBodyVisitor(mv);
        }

        /** 方法体指令重写：类型 / 字段访问 / 方法调用 / LDC 字符串。 */
        private final class MethodBodyVisitor extends MethodVisitor {

            private MethodBodyVisitor(MethodVisitor delegate) {
                super(Opcodes.ASM9, delegate);
            }

            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                String annDesc = registry.translateDescriptor(descriptor);
                return super.visitAnnotation(annDesc, visible);
            }

            @Override
            public void visitTypeInsn(int opcode, String type) {
                String newType = translateInternal(type);
                if (!Objects.equals(newType, type)) {
                    markRewritten();
                    traces.add(new MemberTrace("TYPE", type, null, null, true, "type → " + newType));
                }
                super.visitTypeInsn(opcode, newType);
            }

            @Override
            public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                String newOwner = translateInternal(owner);
                String newDesc = registry.translateDescriptor(descriptor);
                String newName = resolveMember("INSN_FIELD", owner, newDesc, name, true);
                if (!Objects.equals(newOwner, owner) || !Objects.equals(newDesc, descriptor)
                        || !Objects.equals(newName, name)) {
                    markRewritten();
                }
                super.visitFieldInsn(opcode, newOwner, newName, newDesc);
            }

            @Override
            public void visitMethodInsn(int opcode, String owner, String name,
                                        String descriptor, boolean isInterface) {
                String newOwner = translateInternal(owner);
                String newDesc = registry.translateDescriptor(descriptor);
                String newName = resolveMember("INSN_METHOD", owner, newDesc, name, false);
                if (!Objects.equals(newOwner, owner) || !Objects.equals(newDesc, descriptor)
                        || !Objects.equals(newName, name)) {
                    markRewritten();
                }
                super.visitMethodInsn(opcode, newOwner, newName, newDesc, isInterface);
            }

            @Override
            public void visitLdcInsn(Object value) {
                // 保守换算：仅当字符串为 intermediary 内部名（斜杠形式）时翻译；
                // 点分二进制名、普通字符串常量一律保留。
                if (value instanceof String s && s.indexOf('/') >= 0
                        && registry.isIntermediaryName(s)) {
                    String t = registry.translateInternalName(s);
                    if (!Objects.equals(t, s)) {
                        markRewritten();
                        traces.add(new MemberTrace("LDC", s, null, null, true, "ldc → " + t));
                    }
                    super.visitLdcInsn(t);
                    return;
                }
                super.visitLdcInsn(value);
            }
        }
    }

    // ------------------------------------------------------------------
    // 名字换算与留痕
    // ------------------------------------------------------------------

    private String translateInternal(String internal) {
        if (internal == null) {
            return null;
        }
        return registry.translateInternalName(internal);
    }

    /**
     * 成员名换算：非 intermediary owner、构造方法 / 未命中均保留原名并留痕；命中返回 obf 名。
     *
     * @param kind   触点类型（FIELD / METHOD / INSN_FIELD / INSN_METHOD）
     * @param owner  归属类原始内部名（intermediary 形态）
     * @param desc   翻译后描述符
     * @param name   原始成员名
     * @param field  true 走字段门面；false 走方法门面
     * @return obf 成员名或原名
     */
    private String resolveMember(String kind, String owner, String desc, String name, boolean field) {
        if (owner == null || name == null) {
            return name;
        }
        if ("<init>".equals(name) || "<clinit>".equals(name)) {
            return name;
        }
        if (!registry.isIntermediaryName(owner)) {
            traces.add(new MemberTrace(kind, owner, name, desc, false, "非 intermediary owner，保留原名"));
            return name;
        }
        String obf = field
                ? registry.fieldIntermediaryToObf(owner, desc, name)
                : registry.methodIntermediaryToObf(owner, desc, name);
        if (obf == null) {
            traces.add(new MemberTrace(kind, owner, name, desc, false, "映射未命中，保留原名"));
            return name;
        }
        traces.add(new MemberTrace(kind, owner, name, desc, true, "→ " + obf));
        return obf;
    }
}
