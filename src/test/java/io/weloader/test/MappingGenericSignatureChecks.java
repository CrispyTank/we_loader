package io.weloader.test;

import io.weloader.core.mapping.MappingRewriteTransformer;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * C7 映射残留子项离线链路断言：泛型感知描述符 / 签名解析、成员查询 intermediary 描述符、
 * 注解成员值翻译。
 *
 * <p>全部使用合成 tiny v2 夹具与 ASM 合成字节码：不加载真实 MC 类、不读取真实映射 blob、
 * 不联网；夹具类型为虚构的 {@code net/minecraft/class_1/2} 与内部类 {@code class_1$class_9}，
 * 不内嵌任何真实 MC FQN / 符号。</p>
 *
 * <p>覆盖正反例：简单描述符命中、带类型实参的对象引用内嵌翻译（{@code java/util/List} 保留）、
 * 形参表 bound 命中、通配符上 / 下界与 {@code *}、内部类、数组、未命中 intermediary 与非 MC
 * 类型恒等保留、空注册表直通、成员三元组用 intermediary 描述符命中 obf 字段 / 方法名、
 * 注解枚举 / 嵌套注解 / 类名数组成员值递归翻译。</p>
 *
 * <p>真实 MC 类兼容性 BLOCKED-on-real-MC；named 段仅用于展示，不在本链路参与类委派。</p>
 */
public final class MappingGenericSignatureChecks {

    private MappingGenericSignatureChecks() {
    }

    private static final String C1 = "net/minecraft/class_1";
    private static final String C2 = "net/minecraft/class_2";
    private static final String C3 = C1 + "$class_9";
    private static final String O1 = "aaa";
    private static final String O2 = "bbb";
    private static final String O3 = "ccc";

    /**
     * 合成 tiny v2 夹具：official(obf) ↔ intermediary，字段 / 方法描述符按真实 tiny 惯例
     * 以 intermediary 命名空间登记（{@code Lnet/minecraft/class_x;}）。字段 / 方法条目
     * 缩进在归属类 {@link #C1} 的类行之下。
     */
    private static final String FIXTURE_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c " + O1 + " " + C1 + "\n"
            + "\tf L" + C1 + "; fieldA fieldB\n"
            + "\tm (L" + C1 + ";)V methodA methodB\n"
            + "c " + O2 + " " + C2 + "\n"
            + "c " + O3 + " " + C3 + "\n";

    public static void run() throws Exception {
        checkDescriptorAndSignatureTranslation();
        checkMemberQueryByIntermediaryDescriptor();
        checkAnnotationValuesTranslated();
        checkIdentityAndEmptyRegistry();
    }

    // ------------------------------------------------------------------
    // 1. 文本级：描述符 / 泛型签名泛型感知翻译正反例
    // ------------------------------------------------------------------

    private static void checkDescriptorAndSignatureTranslation() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));
            TestSuite.recordCheck(registry.isAvailable(), "夹具注入后注册表 isAvailable 为 true");

            // 简单方法描述符：形参对象类型命中
            String simple = "(L" + C1 + ";)V";
            TestSuite.recordCheck(("(" + "L" + O1 + ";)V").equals(registry.translateDescriptor(simple)),
                    "简单描述符 " + simple + " → " + registry.translateDescriptor(simple));

            // 带类型实参的对象引用：内嵌 intermediary 翻译，java/util/List 保留
            String generic = "Ljava/util/List<L" + C1 + ";>;";
            String genericExpected = "Ljava/util/List<L" + O1 + ";>;";
            TestSuite.recordCheck(genericExpected.equals(registry.translateSignature(generic)),
                    "泛型签名内嵌引用翻译 " + generic + " → " + registry.translateSignature(generic));
            TestSuite.recordCheck(registry.translateSignature(generic).contains("java/util/List"),
                    "非 MC 宿主类型 java/util/List 保留");

            // 嵌套类型实参：List<List<class_1>>
            String nested = "Ljava/util/List<Ljava/util/List<L" + C1 + ";>;>;";
            String nestedExpected = "Ljava/util/List<Ljava/util/List<L" + O1 + ";>;>;";
            TestSuite.recordCheck(nestedExpected.equals(registry.translateSignature(nested)),
                    "嵌套类型实参内嵌引用翻译 " + nested + " → " + registry.translateSignature(nested));

            // 泛型形参表：单形参 bound 命中
            String typeParam = "<T:L" + C1 + ";>";
            TestSuite.recordCheck(("<T:L" + O1 + ";>").equals(registry.translateSignature(typeParam)),
                    "形参表 bound 翻译 " + typeParam + " → " + registry.translateSignature(typeParam));

            // 泛型形参表：双形参多 bound
            String twoParams = "<K:L" + C1 + ";V:L" + C2 + ";>";
            String twoExpected = "<K:L" + O1 + ";V:L" + O2 + ";>";
            TestSuite.recordCheck(twoExpected.equals(registry.translateSignature(twoParams)),
                    "双形参 bound 翻译 " + twoParams + " → " + registry.translateSignature(twoParams));

            // 通配符上界 + / 下界 - 内引用命中，星号保留
            String upper = "Ljava/util/List<+L" + C1 + ";>;";
            TestSuite.recordCheck(("Ljava/util/List<+L" + O1 + ";>;").equals(registry.translateSignature(upper)),
                    "通配符上界引用翻译 " + upper + " → " + registry.translateSignature(upper));
            String lower = "Ljava/util/List<-L" + C2 + ";>;";
            TestSuite.recordCheck(("Ljava/util/List<-L" + O2 + ";>;").equals(registry.translateSignature(lower)),
                    "通配符下界引用翻译 " + lower + " → " + registry.translateSignature(lower));
            String star = "Ljava/util/List<*>;";
            TestSuite.recordCheck(star.equals(registry.translateSignature(star)),
                    "通配符星号原样保留 " + star);

            // 内部类引用命中
            String inner = "L" + C3 + ";";
            TestSuite.recordCheck(("L" + O3 + ";").equals(registry.translateDescriptor(inner)),
                    "内部类描述符翻译 " + inner + " → " + registry.translateDescriptor(inner));

            // 数组元素类型命中
            String array = "[L" + C2 + ";";
            TestSuite.recordCheck(("[L" + O2 + ";").equals(registry.translateDescriptor(array)),
                    "数组描述符元素类型翻译 " + array + " → " + registry.translateDescriptor(array));

            // 非 MC 类型 / 未命中 intermediary 恒等保留
            TestSuite.recordCheck("Lcom/example/Foo;".equals(registry.translateDescriptor("Lcom/example/Foo;")),
                    "模组自有包 com/example/Foo 恒等保留");
            TestSuite.recordCheck("java/lang/String".equals(registry.translateDescriptor("java/lang/String")),
                    "java/* 类恒等保留");
            TestSuite.recordCheck(("Lnet/minecraft/class_999;").equals(
                            registry.translateDescriptor("Lnet/minecraft/class_999;")),
                    "未命中 intermediary 类恒等保留");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 2. 成员查询：三元组用原始 intermediary 描述符命中 obf 字段 / 方法名
    // ------------------------------------------------------------------

    private static void checkMemberQueryByIntermediaryDescriptor() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));

            String fieldDesc = "L" + C1 + ";";
            TestSuite.recordCheck("fieldA".equals(registry.fieldIntermediaryToObf(C1, fieldDesc, "fieldB")),
                    "字段三元组 " + C1 + "/" + fieldDesc + "/fieldB → fieldA，实际 "
                            + registry.fieldIntermediaryToObf(C1, fieldDesc, "fieldB"));

            String methodDesc = "(L" + C1 + ";)V";
            TestSuite.recordCheck("methodA".equals(registry.methodIntermediaryToObf(C1, methodDesc, "methodB")),
                    "方法三元组 " + C1 + "/" + methodDesc + "/methodB → methodA，实际 "
                            + registry.methodIntermediaryToObf(C1, methodDesc, "methodB"));

            TestSuite.recordCheck(registry.fieldIntermediaryToObf(C1, fieldDesc, "missingField") == null,
                    "未命中字段 intermediary 返回 null");
            TestSuite.recordCheck(registry.methodIntermediaryToObf(C1, methodDesc, "missingMethod") == null,
                    "未命中方法 intermediary 返回 null");

            // 转换器字节码链路：MC 归属类声明字段 / 方法名命中 obf 名
            byte[] owned = syntheticMcOwnedClass();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform(C1, owned, MappingGenericSignatureChecks.class.getClassLoader());
            Probe probe = readBack(out);
            TestSuite.recordCheck("Laaa;".equals(probe.fields.get("fieldA")),
                    "转换器字段 fieldB/L" + C1 + "; → fieldA/Laaa;，实际 " + probe.fields);
            TestSuite.recordCheck("(Laaa;)V".equals(probe.methods.get("methodA")),
                    "转换器方法 methodB/(L" + C1 + ";)V → methodA/(Laaa;)V，实际 " + probe.methods);
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 3. 注解成员值：枚举归属 / 嵌套注解 / 类名数组递归翻译
    // ------------------------------------------------------------------

    private static void checkAnnotationValuesTranslated() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));

            byte[] original = syntheticAnnotationProbe();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform("com/example/AnnProbe", original,
                    MappingGenericSignatureChecks.class.getClassLoader());
            Probe probe = readBack(out);

            TestSuite.recordCheck(probe.annotationDescs.contains("L" + O1 + ";"),
                    "注解描述符翻译为 L" + O1 + ";，实际 " + probe.annotationDescs);
            TestSuite.recordCheck(probe.enumOwners.contains("L" + O2 + ";"),
                    "注解枚举归属描述符翻译为 L" + O2 + ";，实际 " + probe.enumOwners);
            TestSuite.recordCheck(probe.nestedAnnotations.contains("L" + O1 + ";"),
                    "嵌套注解描述符翻译为 L" + O1 + ";，实际 " + probe.nestedAnnotations);
            TestSuite.recordCheck(probe.arrayClasses.contains("L" + O2 + ";"),
                    "类名数组元素 Class 描述符翻译为 L" + O2 + ";，实际 " + probe.arrayClasses);
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 4. 空注册表：恒等保留 + 字节直通
    // ------------------------------------------------------------------

    private static void checkIdentityAndEmptyRegistry() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyMappings.empty());
            TestSuite.recordCheck(!registry.isAvailable(), "空注册表 isAvailable 为 false");

            String desc = "(L" + C1 + ";I)V";
            TestSuite.recordCheck(desc.equals(registry.translateDescriptor(desc)),
                    "空注册表描述符恒等保留");
            String sig = "Ljava/util/List<L" + C1 + ";>;";
            TestSuite.recordCheck(sig.equals(registry.translateSignature(sig)),
                    "空注册表泛型签名恒等保留");

            byte[] original = syntheticMcOwnedClass();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform(C1, original,
                    MappingGenericSignatureChecks.class.getClassLoader());
            TestSuite.recordCheck(out == original, "空注册表直通返回原字节数组引用");
            TestSuite.recordCheck(transformer.getTraceCount() == 0, "空注册表不产生留痕");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 合成字节码与回读
    // ------------------------------------------------------------------

    /** MC 归属类样本：声明字段 fieldB 与方法 methodB，描述符为 intermediary 命名空间。 */
    private static byte[] syntheticMcOwnedClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, C1, null, "java/lang/Object", null);
        FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE, "fieldB", "L" + C1 + ";", null, null);
        fv.visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "methodB", "(L" + C1 + ";)V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** 注解探针：类注解含枚举值、嵌套注解与 Class 数组三类成员值。 */
    private static byte[] syntheticAnnotationProbe() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "com/example/AnnProbe", null,
                "java/lang/Object", null);

        AnnotationVisitor ann = cw.visitAnnotation("L" + C1 + ";", false);
        ann.visitEnum("stage", "L" + C2 + ";", "CONST_A");

        AnnotationVisitor nested = ann.visitAnnotation("inner", "L" + C1 + ";");
        nested.visitEnd();

        AnnotationVisitor arr = ann.visitArray("classes");
        arr.visit("c", Type.getType("L" + C2 + ";"));
        arr.visitEnd();
        ann.visitEnd();

        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "probe", "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** 回读快照：字段 / 方法表与注解成员值触点。 */
    private static final class Probe {
        private final Map<String, String> fields = new LinkedHashMap<>();
        private final Map<String, String> methods = new LinkedHashMap<>();
        private final List<String> annotationDescs = new ArrayList<>();
        private final List<String> enumOwners = new ArrayList<>();
        private final List<String> nestedAnnotations = new ArrayList<>();
        private final List<String> arrayClasses = new ArrayList<>();
    }

    private static Probe readBack(byte[] bytes) {
        Probe probe = new Probe();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public FieldVisitor visitField(int access, String name, String descriptor,
                                           String signature, Object value) {
                probe.fields.put(name, descriptor);
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                probe.methods.put(name, descriptor);
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                        probe.annotationDescs.add(descriptor);
                        return collect(probe, descriptor);
                    }
                };
            }

            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                probe.annotationDescs.add(descriptor);
                return collect(probe, descriptor);
            }
        }, 0);
        return probe;
    }

    /** 收集注解成员值触点：枚举归属、嵌套注解、数组元素 Class（Type 下发）。 */
    private static AnnotationVisitor collect(Probe probe, String ignored) {
        return new AnnotationVisitor(Opcodes.ASM9) {
            @Override
            public void visit(String name, Object value) {
                if (value instanceof Type type && type.getSort() == Type.OBJECT) {
                    probe.arrayClasses.add(type.getDescriptor());
                }
            }

            @Override
            public void visitEnum(String name, String descriptor, String value) {
                probe.enumOwners.add(descriptor);
            }

            @Override
            public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                probe.nestedAnnotations.add(descriptor);
                return this;
            }

            @Override
            public AnnotationVisitor visitArray(String name) {
                return this;
            }
        };
    }
}
