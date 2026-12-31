package io.weloader.core.mapping;

import io.weloader.classloader.ClassByteTransformer;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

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
 *       「归属类 intermediary 内部名 + 原始 intermediary 描述符 + intermediary 名」三元组走
 *       {@link MappingRegistry#fieldIntermediaryToObf} 查 obf 名；翻译后描述符仅用于常量池输出；</li>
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
 *   <li>泛型签名（Signature）内对象引用、内部类表（inner-class）名、注解描述符与注解成员值
 *       （枚举常量、嵌套注解、类名数组、{@code Class} 字面量）已做名字换算；
 *       签名形参表边界、通配符上下界内的复杂复合类型属尽力覆盖，畸形结构恒等保留。</li>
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
            AnnotationVisitor av = super.visitAnnotation(newDesc, visible);
            return new TranslatingAnnotationVisitor(av);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor,
                                       String signature, Object value) {
            String newDesc = registry.translateDescriptor(descriptor);
            String newSignature = registry.translateSignature(signature);
            String newName = resolveMember("FIELD", currentInternalName, descriptor, newDesc, name, true);
            if (!Objects.equals(newDesc, descriptor) || !Objects.equals(newName, name)) {
                markRewritten();
            }
            FieldVisitor fv = super.visitField(access, newName, newDesc, newSignature, value);
            return new FieldVisitor(Opcodes.ASM9, fv) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    String annDesc = registry.translateDescriptor(descriptor);
                    AnnotationVisitor av = super.visitAnnotation(annDesc, visible);
                    return new TranslatingAnnotationVisitor(av);
                }
            };
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                         String signature, String[] exceptions) {
            String newDesc = registry.translateDescriptor(descriptor);
            String newSignature = registry.translateSignature(signature);
            String newName = resolveMember("METHOD", currentInternalName, descriptor, newDesc, name, false);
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
                AnnotationVisitor av = super.visitAnnotation(annDesc, visible);
                return new TranslatingAnnotationVisitor(av);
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
                String newName = resolveMember("INSN_FIELD", owner, descriptor, newDesc, name, true);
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
                String newName = resolveMember("INSN_METHOD", owner, descriptor, newDesc, name, false);
                if (!Objects.equals(newOwner, owner) || !Objects.equals(newDesc, descriptor)
                        || !Objects.equals(newName, name)) {
                    markRewritten();
                }
                super.visitMethodInsn(opcode, newOwner, newName, newDesc, isInterface);
            }

            @Override
            public void visitLdcInsn(Object value) {
                // 类字面量：Type(OBJECT sort) 内部名翻译；其余 Type（数组 / 原始类型）与标量透传。
                if (value instanceof Type type && type.getSort() == Type.OBJECT) {
                    String newInternal = translateInternal(type.getInternalName());
                    Object remapped = type.getInternalName().equals(newInternal)
                            ? value : Type.getObjectType(newInternal);
                    if (remapped != value) {
                        markRewritten();
                        traces.add(new MemberTrace("LDC_TYPE", type.getInternalName(), null, null, true,
                                "ldc class → " + newInternal));
                    }
                    super.visitLdcInsn(remapped);
                    return;
                }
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

            @Override
            public void visitInvokeDynamicInsn(String name, String descriptor,
                                              Handle bsmHandle, Object[] bsmArgs) {
                String newDesc = registry.translateDescriptor(descriptor);
                Handle newBsm = remapHandle(bsmHandle);
                Object[] newArgs = remapBsmArgs(bsmArgs);
                if (!Objects.equals(newDesc, descriptor) || !Objects.equals(newBsm, bsmHandle)
                        || !Objects.deepEquals(newArgs, bsmArgs)) {
                    markRewritten();
                }
                super.visitInvokeDynamicInsn(name, newDesc, newBsm, newArgs);
            }

            @Override
            public void visitLocalVariable(String name, String descriptor, String signature,
                                          org.objectweb.asm.Label start, org.objectweb.asm.Label end,
                                          int index) {
                String newDesc = registry.translateDescriptor(descriptor);
                String newSignature = registry.translateSignature(signature);
                if (!Objects.equals(newDesc, descriptor) || !Objects.equals(newSignature, signature)) {
                    markRewritten();
                }
                super.visitLocalVariable(name, newDesc, newSignature, start, end, index);
            }

            @Override
            public void visitMultiANewArrayInsn(String descriptor, int dims) {
                String newDesc = registry.translateDescriptor(descriptor);
                if (!Objects.equals(newDesc, descriptor)) {
                    markRewritten();
                    traces.add(new MemberTrace("MULTIANEWARRAY", null, null, descriptor, true,
                            "array desc → " + newDesc));
                }
                super.visitMultiANewArrayInsn(newDesc, dims);
            }

            @Override
            public void visitFrame(int type, int nLocal, Object[] local, int nStack, Object[] stack) {
                Object[] newLocal = translateFrameEntries(local);
                Object[] newStack = translateFrameEntries(stack);
                if (!Objects.deepEquals(newLocal, local) || !Objects.deepEquals(newStack, stack)) {
                    markRewritten();
                }
                super.visitFrame(type, nLocal, newLocal, nStack, newStack);
            }
        }

        /**
         * 重映射 bootstrap 方法句柄：owner 内部名翻译；字段句柄（tag 1–8）走字段三元组，
         * 方法句柄（tag 9–13）走方法三元组；描述符翻译；isInterface 保留。未命中保留原名。
         */
        private Handle remapHandle(Handle handle) {
            if (handle == null) {
                return null;
            }
            int tag = handle.getTag();
            boolean fieldHandle = tag >= Opcodes.H_GETFIELD && tag <= Opcodes.H_PUTSTATIC;
            String newOwner = translateInternal(handle.getOwner());
            String origDesc = handle.getDesc();
            String newDesc = registry.translateDescriptor(origDesc);
            String newName = resolveMember(fieldHandle ? "BSM_FIELD" : "BSM_METHOD",
                    handle.getOwner(), origDesc, newDesc, handle.getName(), fieldHandle);
            return new Handle(tag, newOwner, newName, newDesc, handle.isInterface());
        }

        /**
         * 遍历 invokedynamic 引导参数：{@link Handle} 同 {@link #remapHandle} 重映射；
         * {@link Type} 且 OBJECT sort 内部名翻译；String / 原始值 / 数组 Type 等其余形态恒等透传。
         */
        private Object[] remapBsmArgs(Object[] bsmArgs) {
            if (bsmArgs == null) {
                return null;
            }
            Object[] out = new Object[bsmArgs.length];
            for (int i = 0; i < bsmArgs.length; i++) {
                Object arg = bsmArgs[i];
                if (arg instanceof Handle handle) {
                    out[i] = remapHandle(handle);
                } else if (arg instanceof Type type) {
                    if (type.getSort() == Type.OBJECT) {
                        String newInternal = translateInternal(type.getInternalName());
                        out[i] = type.getInternalName().equals(newInternal)
                                ? arg : Type.getObjectType(newInternal);
                    } else if (type.getSort() == Type.METHOD) {
                        // 引导参数内的方法类型（MethodType）描述符同样含 intermediary 类引用，
                        // 翻译描述符后按方法类型重建；数组 / 原始类型等其余形态恒等透传。
                        String newDesc = registry.translateDescriptor(type.getDescriptor());
                        out[i] = type.getDescriptor().equals(newDesc)
                                ? arg : Type.getMethodType(newDesc);
                    } else {
                        out[i] = arg;
                    }
                } else {
                    out[i] = arg;
                }
            }
            return out;
        }

        /**
         * 帧条目翻译：对象类型以 {@link String} 内部名出现；跳过数组前缀（{@code [}）、
         * {@code Object} / {@code java/lang/Object}；{@link Integer} 哨兵（TOP/INTEGER/...）
         * 与 Label 等其余形态原样保留。
         */
        private Object[] translateFrameEntries(Object[] entries) {
            if (entries == null) {
                return null;
            }
            Object[] out = entries.clone();
            for (int i = 0; i < entries.length; i++) {
                Object entry = entries[i];
                if (entry instanceof String s) {
                    if (!s.startsWith("[") && !"java/lang/Object".equals(s) && !"Object".equals(s)) {
                        out[i] = translateInternal(s);
                    }
                }
            }
            return out;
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
     * <p>成员三元组查询以原始 intermediary 描述符为准（tiny 模型登记的描述符即 intermediary
     * 命名空间）；翻译后（obf）描述符只用于常量池输出，不作为查询键。为兼容历史 / 合成夹具中
     * 以 obf 描述符登记的条目，原始描述符未命中时再用翻译后描述符兜底重试一次。</p>
     *
     * @param kind           触点类型（FIELD / METHOD / INSN_FIELD / INSN_METHOD）
     * @param owner          归属类原始内部名（intermediary 形态）
     * @param origDesc       原始 intermediary 描述符（查询键）
     * @param translatedDesc 翻译后 obf 描述符（仅输出 / 兜底重试）
     * @param name           原始成员名
     * @param field          true 走字段门面；false 走方法门面
     * @return obf 成员名或原名
     */
    private String resolveMember(String kind, String owner, String origDesc, String translatedDesc,
                                 String name, boolean field) {
        if (owner == null || name == null) {
            return name;
        }
        if ("<init>".equals(name) || "<clinit>".equals(name)) {
            return name;
        }
        if (!registry.isIntermediaryName(owner)) {
            traces.add(new MemberTrace(kind, owner, name, origDesc, false, "非 intermediary owner，保留原名"));
            return name;
        }
        String obf = queryMember(field, owner, origDesc, name);
        if (obf == null && !Objects.equals(origDesc, translatedDesc)) {
            // 兼容兜底：历史 / 合成夹具以 obf 描述符登记时，用翻译后描述符再查一次。
            obf = queryMember(field, owner, translatedDesc, name);
        }
        if (obf == null) {
            traces.add(new MemberTrace(kind, owner, name, origDesc, false, "映射未命中，保留原名"));
            return name;
        }
        traces.add(new MemberTrace(kind, owner, name, origDesc, true, "→ " + obf));
        return obf;
    }

    private String queryMember(boolean field, String owner, String desc, String name) {
        return field
                ? registry.fieldIntermediaryToObf(owner, desc, name)
                : registry.methodIntermediaryToObf(owner, desc, name);
    }

    /**
     * 注解访客包装：递归翻译注解成员值内出现的 intermediary 类名——枚举常量归属描述符、
     * 嵌套注解描述符、数组元素 {@code Class} 类型与元素注解 / 枚举；非 intermediary 值原样保留。
     * 标量值（字符串、原始类型、包装类型）经基类透传，不做名字换算。
     *
     * <p>适配说明：本仓库 vendored ASM 分叉以 {@code visitEnum} 回调枚举值，类字面量经
     * {@code visit(name, Type)} 下发（{@link Type#getSort()} 为 {@link Type#OBJECT}），
     * 无独立 {@code visitClass} 回调；类名翻译在 {@link #visit} 的 Type 对象上完成。</p>
     */
    private final class TranslatingAnnotationVisitor extends AnnotationVisitor {

        private TranslatingAnnotationVisitor(AnnotationVisitor delegate) {
            super(Opcodes.ASM9, delegate);
        }

        @Override
        public void visit(String name, Object value) {
            if (value instanceof Type type && type.getSort() == Type.OBJECT) {
                String newInternal = translateInternal(type.getInternalName());
                Object remapped = type.getInternalName().equals(newInternal)
                        ? value : Type.getObjectType(newInternal);
                super.visit(name, remapped);
                return;
            }
            super.visit(name, value);
        }

        @Override
        public void visitEnum(String name, String descriptor, String value) {
            super.visitEnum(name, registry.translateDescriptor(descriptor), value);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String name, String descriptor) {
            String newDesc = registry.translateDescriptor(descriptor);
            AnnotationVisitor nested = super.visitAnnotation(name, newDesc);
            return new TranslatingAnnotationVisitor(nested);
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            AnnotationVisitor array = super.visitArray(name);
            return new TranslatingAnnotationVisitor(array);
        }
    }
}
