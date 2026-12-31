package io.weloader.test;

import io.weloader.core.mapping.MappingRewriteTransformer;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * beta.7 翻译形态全覆盖离线断言：invokedynamic 引导（MethodType 描述符 / BSM 句柄 /
 * bsmArgs 句柄与 Class Type）、LDC Class 字面量 Type、局部变量描述符 / 签名、
 * 多维数组描述符、栈帧内部名；非 intermediary / 未命中恒等保留、空注册表直通。
 *
 * <p>全部使用合成 tiny v2 夹具与 ASM 合成字节码：不加载真实 MC 类、不读取真实映射 blob、
 * 不联网；夹具类型为虚构的 {@code net/minecraft/class_1/2}，不内嵌任何真实 MC FQN / 符号。</p>
 *
 * <p>真实 MC 类兼容性 BLOCKED-on-real-MC；本 harness 只验证字节码访客触点的翻译链路。</p>
 */
public final class RewriteTouchpointChecks {

    private RewriteTouchpointChecks() {
    }

    private static final String C1 = "net/minecraft/class_1";
    private static final String C2 = "net/minecraft/class_2";
    private static final String O1 = "aaa";
    private static final String O2 = "bbb";
    private static final String NON_MC = "com/example/Foo";

    private static final String FIXTURE_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c " + O1 + " " + C1 + "\n"
            + "\tm (L" + C1 + ";)V methodA methodB\n"
            + "c " + O2 + " " + C2 + "\n";

    public static void run() throws Exception {
        checkBytecodeTouchpointsTranslated();
        checkIdentityAndEmptyRegistry();
    }

    // ------------------------------------------------------------------
    // 1. 方法体新触点：indiy / LDC Type / 局部变量 / 多维数组 / 帧
    // ------------------------------------------------------------------

    private static void checkBytecodeTouchpointsTranslated() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));
            TestSuite.recordCheck(registry.isAvailable(), "夹具注入后注册表 isAvailable 为 true");

            byte[] original = syntheticTouchProbe();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform("com/example/TouchProbe", original,
                    RewriteTouchpointChecks.class.getClassLoader());
            Probe probe = readBack(out);

            // invokedynamic 方法描述符
            TestSuite.recordCheck(("(" + "L" + O1 + ";)L" + O2 + ";")
                            .equals(probe.indyDescriptor),
                    "indy MethodType 描述符翻译 " + probe.indyDescriptor);
            // BSM 句柄：非 MC 宿主恒等保留
            TestSuite.recordCheck("com/example/Bsm".equals(probe.bsmOwner)
                            && "bootstrap".equals(probe.bsmName) && "()V".equals(probe.bsmDesc),
                    "BSM 句柄非 MC 宿主恒等保留: " + probe.bsmOwner + "/" + probe.bsmName
                            + " " + probe.bsmDesc);
            // bsmArgs：Class Type(OBJECT) 翻译
            TestSuite.recordCheck(probe.bsmArgTypes.contains("L" + O1 + ";"),
                    "bsmArgs Class Type 翻译为 L" + O1 + ";，实际 " + probe.bsmArgTypes);
            // bsmArgs：方法句柄 owner/name/desc 三元组重映射
            TestSuite.recordCheck((O1 + "|methodA|(L" + O1 + ";)V").equals(probe.bsmArgHandle),
                    "bsmArgs 方法句柄重映射 " + probe.bsmArgHandle);
            // bsmArgs：方法类型 Type(METHOD sort) 描述符同样翻译
            TestSuite.recordCheck(("(L" + O1 + ";)V").equals(probe.bsmArgMethodType),
                    "bsmArgs 方法类型 Type 描述符翻译 " + probe.bsmArgMethodType);

            // LDC Class 字面量 Type
            TestSuite.recordCheck(probe.ldcTypes.contains("L" + O1 + ";"),
                    "LDC Class Type 翻译为 L" + O1 + ";，实际 " + probe.ldcTypes);
            TestSuite.recordCheck(probe.ldcTypes.contains("L" + NON_MC + ";"),
                    "LDC 非 MC Class Type 恒等保留: " + probe.ldcTypes);

            // 局部变量描述符 + 签名
            Map.Entry<String, String> local = probe.localVariables.entrySet().stream().findFirst()
                    .orElse(null);
            TestSuite.recordCheck(local != null && ("L" + O1 + ";").equals(local.getKey()),
                    "局部变量描述符翻译 " + (local == null ? "<缺失>" : local.getKey()));
            TestSuite.recordCheck(local != null
                            && ("Ljava/util/List<L" + O1 + ";>;").equals(local.getValue()),
                    "局部变量签名翻译 " + (local == null ? "<缺失>" : local.getValue()));

            // 多维数组描述符
            String expectedArray = "[[L" + O1 + ";";
            TestSuite.recordCheck(probe.multiArrayDescs.contains(expectedArray),
                    "多维数组描述符翻译 " + probe.multiArrayDescs + " 期望 " + expectedArray);
            TestSuite.recordCheck(probe.multiArrayDescs.stream().noneMatch(C1::contains),
                    "多维数组描述符无残留 intermediary: " + probe.multiArrayDescs);

            // 栈帧内部名
            TestSuite.recordCheck(probe.frameLocals.contains(O1),
                    "栈帧局部对象内部名翻译 " + probe.frameLocals);
            TestSuite.recordCheck(probe.frameLocals.stream().noneMatch(C1::equals),
                    "栈帧局部无残留 intermediary: " + probe.frameLocals);
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 2. 空注册表：恒等保留 + 字节直通
    // ------------------------------------------------------------------

    private static void checkIdentityAndEmptyRegistry() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyMappings.empty());
            byte[] original = syntheticTouchProbe();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform("com/example/TouchProbe", original,
                    RewriteTouchpointChecks.class.getClassLoader());
            TestSuite.recordCheck(out == original, "空注册表直通返回原字节数组引用");
            TestSuite.recordCheck(transformer.getTraceCount() == 0, "空注册表不产生留痕");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 合成字节码与回读
    // ------------------------------------------------------------------

    /** 合成探针类：方法体覆盖 indy / LDC Type / 局部变量 / 多维数组 / 帧五类触点。 */
    private static byte[] syntheticTouchProbe() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "com/example/TouchProbe", null,
                "java/lang/Object", null);

        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "probe", "()V", null, null);
        mv.visitCode();
        Label start = new Label();
        Label end = new Label();
        mv.visitLocalVariable("v", "L" + C1 + ";",
                "Ljava/util/List<L" + C1 + ";>;", start, end, 0);
        mv.visitLabel(start);
        mv.visitFrame(Opcodes.F_APPEND, 1, new Object[]{C1}, 0, new Object[]{});

        mv.visitLdcInsn(Type.getType("L" + C1 + ";"));
        mv.visitLdcInsn(Type.getType("L" + NON_MC + ";"));
        mv.visitMultiANewArrayInsn("[[L" + C1 + ";", 2);

        Handle bsm = new Handle(Opcodes.H_INVOKESTATIC, "com/example/Bsm", "bootstrap",
                "()V", false);
        Handle argHandle = new Handle(Opcodes.H_INVOKEVIRTUAL, C1, "methodB",
                "(L" + C1 + ";)V", false);
        Object[] bsmArgs = {
                Type.getType("L" + C1 + ";"),
                argHandle,
                Type.getMethodType("(L" + C1 + ";)V")
        };
        mv.visitInvokeDynamicInsn("apply", "(L" + C1 + ";)L" + C2 + ";", bsm, bsmArgs);

        mv.visitLabel(end);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();

        cw.visitEnd();
        return cw.toByteArray();
    }

    /** 回读快照：各类触点翻译后的形态。 */
    private static final class Probe {
        private String indyDescriptor;
        private String bsmOwner;
        private String bsmName;
        private String bsmDesc;
        private final List<String> bsmArgTypes = new ArrayList<>();
        private String bsmArgHandle;
        private String bsmArgMethodType;
        private final List<String> ldcTypes = new ArrayList<>();
        private final Map<String, String> localVariables = new LinkedHashMap<>();
        private final List<String> multiArrayDescs = new ArrayList<>();
        private final List<String> frameLocals = new ArrayList<>();
        private final List<String> frameStack = new ArrayList<>();
    }

    private static Probe readBack(byte[] bytes) {
        Probe probe = new Probe();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitInvokeDynamicInsn(String name, String desc, Handle bsmHandle,
                                                       Object[] bsmArgs) {
                        probe.indyDescriptor = desc;
                        probe.bsmOwner = bsmHandle.getOwner();
                        probe.bsmName = bsmHandle.getName();
                        probe.bsmDesc = bsmHandle.getDesc();
                        if (bsmArgs != null) {
                            for (Object arg : bsmArgs) {
                                if (arg instanceof Type t && t.getSort() == Type.OBJECT) {
                                    probe.bsmArgTypes.add(t.getDescriptor());
                                } else if (arg instanceof Type t && t.getSort() == Type.METHOD) {
                                    probe.bsmArgMethodType = t.getDescriptor();
                                } else if (arg instanceof Handle h) {
                                    probe.bsmArgHandle = h.getOwner() + "|" + h.getName()
                                            + "|" + h.getDesc();
                                }
                            }
                        }
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        if (value instanceof Type t && t.getSort() == Type.OBJECT) {
                            probe.ldcTypes.add(t.getDescriptor());
                        }
                    }

                    @Override
                    public void visitLocalVariable(String name, String descriptor, String signature,
                                                   Label start, Label end, int index) {
                        probe.localVariables.put(descriptor, signature);
                    }

                    @Override
                    public void visitMultiANewArrayInsn(String descriptor, int dims) {
                        probe.multiArrayDescs.add(descriptor);
                    }

                    @Override
                    public void visitFrame(int type, int nLocal, Object[] local, int nStack,
                                           Object[] stack) {
                        collectFrame(local, probe.frameLocals);
                        collectFrame(stack, probe.frameStack);
                    }
                };
            }
        }, 0);
        return probe;
    }

    private static void collectFrame(Object[] entries, List<String> sink) {
        if (entries == null) {
            return;
        }
        for (Object e : entries) {
            if (e instanceof String s) {
                sink.add(s);
            }
        }
    }
}
