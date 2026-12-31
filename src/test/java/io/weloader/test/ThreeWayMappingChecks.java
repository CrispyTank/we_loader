package io.weloader.test;

import io.weloader.core.LoadReport;
import io.weloader.core.LoadReport.FailureKind;
import io.weloader.core.mapping.MappingRewriteTransformer;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.resolve.mapping.MojangClientMappingsParser;
import io.weloader.resolve.mapping.NamedMappings;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.ArrayList;
import java.util.List;

/**
 * C7 三向联接（intermediary ↔ obf ↔ named）离线链路断言。
 *
 * <p>全部使用合成 tiny v2 夹具与合成 client-mappings 文本：不加载真实 MC 类、不读取真实映射
 * blob、不联网。三向联接以 obf 内部名为唯一键（不用 FQN 直接匹配 named↔intermediary）。
 * 覆盖：类三向往返、未命中返回 null、空模型 / 缺文件降级恒等、描述符数组与内部类、
 * 解析器字段 / 方法尽力提取、转换器签名 / 内部类表 / 注解描述符离线回读。</p>
 *
 * <p>真实 MC 类链接、注入点求值 BLOCKED-on-real-MC；成员 named 翻译链路未接入，属 C 类缺口。</p>
 */
public final class ThreeWayMappingChecks {

    private ThreeWayMappingChecks() {
    }

    private static final String C1 = "net/minecraft/class_1";
    private static final String C2 = "net/minecraft/class_2";
    private static final String C3 = "net/minecraft/class_1$class_9";
    private static final String O1 = "obf1";
    private static final String O2 = "obf2";
    private static final String O3 = "obf3";
    private static final String N1 = "com.example.screen.Screen";
    private static final String N2 = "com.example.other.Other";
    private static final String N3 = "com.example.inner.Inner";

    /** 合成 tiny：official(obf) ↔ intermediary，含内部类样本。 */
    private static final String FIXTURE_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c " + O1 + " " + C1 + "\n"
            + "c " + O2 + " " + C2 + "\n"
            + "c " + O3 + " " + C3 + "\n";

    /** 合成 client-mappings：obf ↔ named，含字段 / 方法 / 行号前缀 / 注释行。 */
    private static final String FIXTURE_NAMED = ""
            + "# synthetic comment, must be skipped\n"
            + N1 + " -> " + O1 + ":\n"
            + "    int fieldA -> fldA\n"
            + "    10:10:void methodA() -> mthA\n"
            + N2 + " -> " + O2 + ":\n"
            + N3 + " -> " + O3 + ":\n";

    public static void run() throws Exception {
        checkParserExtracts();
        checkThreeWayRoundTrip();
        checkDescriptorAndInnerClass();
        checkEmptyModelDegrade();
        checkTransformerSignatureInnerAnnotation();
        checkStructuredFailureRecord();
    }

    // ------------------------------------------------------------------
    // 1. 解析器：类 / 字段 / 方法尽力提取，注释行与行号前缀容错
    // ------------------------------------------------------------------

    private static void checkParserExtracts() {
        NamedMappings named = MojangClientMappingsParser.parse(FIXTURE_NAMED);
        TestSuite.recordCheck(named.classCount() == 3,
                "client-mappings 解析出三个类条目，实际 " + named.classCount());
        TestSuite.recordCheck(named.fieldCount() == 1,
                "client-mappings 解析出一个字段条目，实际 " + named.fieldCount());
        TestSuite.recordCheck(named.methodCount() == 1,
                "client-mappings 解析出一个方法条目，实际 " + named.methodCount());
        TestSuite.recordCheck(N1.equals(named.classToNamed(O1)),
                "obf1 → named " + N1 + "，实际 " + named.classToNamed(O1));
        TestSuite.recordCheck(O1.equals(named.classToObf(N1)),
                "named " + N1 + " → obf1，实际 " + named.classToObf(N1));
        TestSuite.recordCheck("fieldA".equals(named.fieldToNamed(O1, "int", "fldA")),
                "字段 obf fldA → named fieldA，实际 " + named.fieldToNamed(O1, "int", "fldA"));
        TestSuite.recordCheck("methodA".equals(named.methodToNamed(O1, "void()", "mthA")),
                "方法 obf mthA → named methodA，实际 " + named.methodToNamed(O1, "void()", "mthA"));
    }

    // ------------------------------------------------------------------
    // 2. 三向往返：intermediary→obf、obf→intermediary、obf→named、named→obf、intermediary→named
    // ------------------------------------------------------------------

    private static void checkThreeWayRoundTrip() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty(), NamedMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY),
                    MojangClientMappingsParser.parse(FIXTURE_NAMED));

            // C1 三向往返
            TestSuite.recordCheck(O1.equals(registry.intermediaryToObf(C1)), C1 + " → obf " + O1);
            TestSuite.recordCheck(C1.equals(registry.obfToIntermediary(O1)), O1 + " → intermediary " + C1);
            TestSuite.recordCheck(N1.equals(registry.obfToNamed(O1)), O1 + " → named " + N1);
            TestSuite.recordCheck(O1.equals(registry.namedToObf(N1)), N1 + " → obf " + O1);
            TestSuite.recordCheck(N1.equals(registry.intermediaryToNamed(C1)),
                    C1 + " → named " + N1 + "（经 obf 中转）");
            String viaObf = registry.obfToNamed(registry.intermediaryToObf(C1));
            TestSuite.recordCheck(N1.equals(viaObf),
                    "intermediary→named 等价于 intermediary→obf→named");

            // C2 / 内部类 C3
            TestSuite.recordCheck(O2.equals(registry.intermediaryToObf(C2)), C2 + " → obf " + O2);
            TestSuite.recordCheck(N2.equals(registry.intermediaryToNamed(C2)), C2 + " → named " + N2);
            TestSuite.recordCheck(O3.equals(registry.intermediaryToObf(C3)), C3 + " → obf " + O3);
            TestSuite.recordCheck(N3.equals(registry.intermediaryToNamed(C3)), C3 + " → named " + N3);
            TestSuite.recordCheck(O3.equals(registry.namedToObf(N3)), N3 + " → obf " + O3);

            // 未命中一律 null
            TestSuite.recordCheck(registry.intermediaryToObf("net/minecraft/class_999") == null,
                    "未知 intermediary 类未命中返回 null");
            TestSuite.recordCheck(registry.obfToNamed("zzz") == null, "未知 obf 未命中返回 null");
            TestSuite.recordCheck(registry.namedToObf("com.example.Missing") == null,
                    "未知 named 未命中返回 null");
            TestSuite.recordCheck(registry.intermediaryToNamed("net/minecraft/class_999") == null,
                    "未知 intermediary 的 intermediary→named 返回 null");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 3. 描述符翻译：数组、内部类、方法形参 / 返回类型
    // ------------------------------------------------------------------

    private static void checkDescriptorAndInnerClass() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty(), NamedMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY),
                    MojangClientMappingsParser.parse(FIXTURE_NAMED));

            TestSuite.recordCheck(("[L" + O1 + ";").equals(registry.translateDescriptor("[L" + C1 + ";")),
                    "数组描述符 [L" + C1 + "; → [L" + O1 + ";，实际 "
                            + registry.translateDescriptor("[L" + C1 + ";"));
            TestSuite.recordCheck(("L" + O3 + ";").equals(registry.translateDescriptor("L" + C3 + ";")),
                    "内部类描述符 L" + C3 + "; → L" + O3 + ";，实际 "
                            + registry.translateDescriptor("L" + C3 + ";"));
            String methodDesc = "(L" + C1 + ";I)L" + C2 + ";";
            String expected = "(L" + O1 + ";I)L" + O2 + ";";
            TestSuite.recordCheck(expected.equals(registry.translateDescriptor(methodDesc)),
                    "方法描述符形参 / 返回类型翻译 " + methodDesc + " → " + expected + "，实际 "
                            + registry.translateDescriptor(methodDesc));
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 4. 空模型：查询返回 null、翻译恒等，不抛异常
    // ------------------------------------------------------------------

    private static void checkEmptyModelDegrade() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty(), NamedMappings.empty()));
        try {
            registry.setMappings(TinyMappings.empty(), NamedMappings.empty());
            TestSuite.recordCheck(!registry.isAvailable(), "空模型 isAvailable 为 false");
            TestSuite.recordCheck(registry.intermediaryToObf(C1) == null, "空模型 intermediary→obf 返回 null");
            TestSuite.recordCheck(registry.obfToNamed(O1) == null, "空模型 obf→named 返回 null");
            TestSuite.recordCheck(registry.intermediaryToNamed(C1) == null, "空模型 intermediary→named 返回 null");
            TestSuite.recordCheck(("[L" + C1 + ";").equals(registry.translateDescriptor("[L" + C1 + ";")),
                    "空模型描述符翻译恒等保留");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 5. 转换器：签名 / 内部类表 / 注解描述符离线合成字节码回读
    // ------------------------------------------------------------------

    private static void checkTransformerSignatureInnerAnnotation() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty(), NamedMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY),
                    MojangClientMappingsParser.parse(FIXTURE_NAMED));

            byte[] original = syntheticProbeClass();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] rewritten = transformer.transform("com/example/Probe", original,
                    ThreeWayMappingChecks.class.getClassLoader());
            TestSuite.recordCheck(rewritten != null && rewritten != original,
                    "签名 / 内部类 / 注解触点产生新字节");

            Probe probe = readBack(rewritten);
            TestSuite.recordCheck(("L" + O1 + ";").equals(probe.classSignature),
                    "类泛型签名内对象引用翻译为 L" + O1 + ";，实际 " + probe.classSignature);
            TestSuite.recordCheck(probe.innerClasses.contains(O3),
                    "内部类表名翻译为 " + O3 + "，实际 " + probe.innerClasses);
            TestSuite.recordCheck(probe.methodAnnotations.contains("L" + O1 + ";"),
                    "方法注解描述符翻译为 L" + O1 + ";，实际 " + probe.methodAnnotations);
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 结构化失败记录：缺失类三向符号（intermediary 原名 / 已尝试 obf / named）可留痕可查
    // ------------------------------------------------------------------

    private static void checkStructuredFailureRecord() {
        LoadReport report = new LoadReport(false);
        report.addSkip("probe.jar", "probe-mod", "LOAD", "入口类不存在", null,
                FailureKind.MISSING_CLASS, C1, null, O1, N1);
        LoadReport.SkipRecord rec = report.getSkipped().get(0);
        TestSuite.recordCheck(C1.equals(rec.getMissingClass()), "失败记录保留 intermediary 原名");
        TestSuite.recordCheck(O1.equals(rec.getAttemptedObf()), "失败记录保留已尝试 obf 名");
        TestSuite.recordCheck(N1.equals(rec.getNamedName()), "失败记录保留可拿到 named 名");

        // 旧签名重载：三向符号缺省为 null，不影响既有调用方
        LoadReport legacy = new LoadReport(false);
        legacy.addSkip("probe.jar", "probe-mod", "LOAD", "reason", null,
                FailureKind.MISSING_CLASS, "ghost.Missing", null);
        LoadReport.SkipRecord old = legacy.getSkipped().get(0);
        TestSuite.recordCheck(old.getAttemptedObf() == null && old.getNamedName() == null,
                "旧签名失败记录三向符号缺省为 null");
    }

    // ------------------------------------------------------------------
    // 合成字节码与回读
    // ------------------------------------------------------------------

    private static byte[] syntheticProbeClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "com/example/Probe",
                "L" + C1 + ";", "java/lang/Object", null);
        cw.visitInnerClass(C3, C1, "class_9", Opcodes.ACC_STATIC);

        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "probe", "()V", null, null);
        mv.visitAnnotation("L" + C1 + ";", false);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static final class Probe {
        private String classSignature;
        private final List<String> innerClasses = new ArrayList<>();
        private final List<String> methodAnnotations = new ArrayList<>();
    }

    private static Probe readBack(byte[] bytes) {
        Probe probe = new Probe();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature,
                              String superName, String[] interfaces) {
                probe.classSignature = signature;
            }

            @Override
            public void visitInnerClass(String name, String outerName, String innerName, int access) {
                probe.innerClasses.add(name);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public org.objectweb.asm.AnnotationVisitor visitAnnotation(String descriptor,
                                                                              boolean visible) {
                        probe.methodAnnotations.add(descriptor);
                        return null;
                    }
                };
            }
        }, 0);
        return probe;
    }
}
