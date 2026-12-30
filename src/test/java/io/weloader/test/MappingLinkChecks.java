package io.weloader.test;

import io.weloader.core.ModLoader;
import io.weloader.exception.ModParseException;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import io.weloader.classloader.ModClassLoader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Track B「intermediary→obf 映射解析落地」离线链路断言。
 *
 * <p>全部使用合成 tiny v2 夹具与合成字节码类：不加载真实 MC 类、不读取真实映射 blob、
 * 不联网。覆盖：类 / 字段 / 方法双向翻译与未命中、解析非法拒绝、空注册表安全降级、
 * intermediary 名形态正反例、ModClassLoader 父委派翻译路径（命中翻译加载 obf 类、
 * 未命中 / 非 intermediary 名按 ClassNotFound 抛出）。</p>
 *
 * <p>命名段边界：本 harness 只验证 intermediary ↔ obf 段；named ↔ obf 联接属 C 类缺口，
 * 不在本轮冒充已验。</p>
 */
public final class MappingLinkChecks {

    private MappingLinkChecks() {
    }

    private static final String C1 = "net/minecraft/class_1";
    private static final String C2 = "net/minecraft/class_2";

    /** 合成 tiny v2 夹具：official(obf) ↔ intermediary，含字段 / 方法与同名描述符隔离样本。 */
    private static final String FIXTURE_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c aaa " + C1 + "\n"
            + "\tf Laaa; fieldA fieldB\n"
            + "\tf Laaa; dupField dupA\n"
            + "\tf I dupField dupB\n"
            + "\tm ()V methodA methodB\n"
            + "c bbb " + C2 + "\n"
            + "\tf Lbbb; fieldC fieldD\n"
            + "\tm ()I methodC methodD\n";

    public static void run() throws Exception {
        checkTinyParseAndTranslation();
        checkEmptyRegistrySafe();
        checkNameDetection();
        checkClassLoaderTranslationPath();
    }

    // ------------------------------------------------------------------
    // 1. 合成 fixture：类 / 字段 / 方法双向翻译、描述符隔离、未命中、非法拒绝
    // ------------------------------------------------------------------

    private static void checkTinyParseAndTranslation() {
        TinyMappings mappings = TinyV2Parser.parse(FIXTURE_TINY);
        IntermediaryResolver resolver = new IntermediaryResolver(mappings);

        TestSuite.recordCheck(mappings.classCount() == 2,
                "夹具解析出两个类条目，实际 " + mappings.classCount());
        TestSuite.recordCheck(mappings.fieldCount() == 4,
                "夹具解析出四个字段条目，实际 " + mappings.fieldCount());
        TestSuite.recordCheck(mappings.methodCount() == 2,
                "夹具解析出两个方法条目，实际 " + mappings.methodCount());

        // 类双向
        TestSuite.recordCheck("aaa".equals(resolver.intermediaryToObf(C1)),
                C1 + " → obf aaa，实际 " + resolver.intermediaryToObf(C1));
        TestSuite.recordCheck(C1.equals(resolver.obfToIntermediary("aaa")),
                "aaa → intermediary " + C1 + "，实际 " + resolver.obfToIntermediary("aaa"));
        TestSuite.recordCheck("bbb".equals(resolver.intermediaryToObf(C2)), C2 + " → obf bbb");
        TestSuite.recordCheck(C2.equals(resolver.obfToIntermediary("bbb")), "bbb → intermediary " + C2);

        // 字段双向 + 描述符隔离
        TestSuite.recordCheck("fieldA".equals(resolver.fieldIntermediaryToObf(C1, "Laaa;", "fieldB")),
                "字段 " + C1 + "/Laaa;/fieldB → fieldA");
        TestSuite.recordCheck("fieldB".equals(resolver.fieldObfToIntermediary("aaa", "Laaa;", "fieldA")),
                "字段 aaa/Laaa;/fieldA → fieldB");
        TestSuite.recordCheck("dupB".equals(resolver.fieldObfToIntermediary("aaa", "I", "dupField")),
                "同名字段按描述符 I 解析为 dupB");
        TestSuite.recordCheck(resolver.fieldIntermediaryToObf(C1, "Laaa;", "missingField") == null,
                "未知字段 intermediary 未命中返回 null");

        // 方法双向
        TestSuite.recordCheck("methodA".equals(resolver.methodIntermediaryToObf(C1, "()V", "methodB")),
                "方法 " + C1 + "/()V/methodB → methodA");
        TestSuite.recordCheck("methodB".equals(resolver.methodObfToIntermediary("aaa", "()V", "methodA")),
                "方法 aaa/()V/methodA → methodB");
        TestSuite.recordCheck("methodD".equals(resolver.methodObfToIntermediary("bbb", "()I", "methodC")),
                "方法 bbb/()I/methodC → methodD");
        TestSuite.recordCheck(resolver.methodIntermediaryToObf(C1, "()V", "missingMethod") == null,
                "未知方法 intermediary 未命中返回 null");

        // 未命中类返回 null
        TestSuite.recordCheck(resolver.intermediaryToObf("net/minecraft/class_999") == null,
                "未知类 intermediary 未命中返回 null");
        TestSuite.recordCheck(resolver.obfToIntermediary("zzz") == null,
                "未知类 obf 未命中返回 null");

        // 非法解析拒绝
        TestSuite.recordCheck(throwsParse("v1 1 0 official intermediary\n"), "未知头行被拒绝");
        TestSuite.recordCheck(throwsParse(
                "tiny 2 0 official intermediary\nc aaa " + C1 + "\n\tx ()V foo bar\n"),
                "未知行类型被拒绝");
        TestSuite.recordCheck(throwsParse(
                "tiny 2 0 official intermediary\n\tf Laaa; fieldA fieldB\n"),
                "无所属类的字段行被拒绝");
        TestSuite.recordCheck(throwsParse("   "), "空映射文本被拒绝");
    }

    // ------------------------------------------------------------------
    // 2. 空注册表：各查询安全返回 null、不抛异常
    // ------------------------------------------------------------------

    private static void checkEmptyRegistrySafe() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyMappings.empty());
            TestSuite.recordCheck(!registry.isAvailable(), "空注册表探针 isAvailable 为 false");
            TestSuite.recordCheck(registry.intermediaryToObf(C1) == null,
                    "空注册表类 intermediary→obf 返回 null");
            TestSuite.recordCheck(registry.obfToIntermediary("aaa") == null,
                    "空注册表类 obf→intermediary 返回 null");
            TestSuite.recordCheck(registry.fieldIntermediaryToObf(C1, "Laaa;", "fieldB") == null,
                    "空注册表字段翻译返回 null");
            TestSuite.recordCheck(registry.methodIntermediaryToObf(C1, "()V", "methodB") == null,
                    "空注册表方法翻译返回 null");
            // 二进制名翻译：非 intermediary 原样返回，intermediary 未命中返回原名
            TestSuite.recordCheck("com.example.Foo".equals(registry.resolveBinaryClassName("com.example.Foo")),
                    "空注册表非 intermediary 二进制名原样返回");
            TestSuite.recordCheck("net.minecraft.class_1".equals(
                    registry.resolveBinaryClassName("net.minecraft.class_1")),
                    "空注册表 intermediary 未命中保留原名");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 3. intermediary 名形态正反例
    // ------------------------------------------------------------------

    private static void checkNameDetection() {
        MappingRegistry registry = MappingRegistry.getInstance();
        TestSuite.recordCheck(registry.isIntermediaryName("net.minecraft.class_3244"),
                "点分 net.minecraft.class_3244 判定为 intermediary");
        TestSuite.recordCheck(registry.isIntermediaryName("net/minecraft/class_1865"),
                "斜杠 net/minecraft/class_1865 判定为 intermediary");
        TestSuite.recordCheck(registry.isIntermediaryName("net.minecraft.class_2561$class_5678"),
                "内部类 $class_5678 后缀判定为 intermediary");

        TestSuite.recordCheck(!registry.isIntermediaryName("com.example.MyMod"),
                "模组自有包名 com.example.MyMod 不判定为 intermediary");
        TestSuite.recordCheck(!registry.isIntermediaryName("class_3244"),
                "裸 class_3244 不带 net/minecraft 前缀不判定");
        TestSuite.recordCheck(!registry.isIntermediaryName("net.minecraft.class_"),
                "缺数字后缀的 class_ 不判定");
        TestSuite.recordCheck(!registry.isIntermediaryName("net/minecraft/foo/Bar"),
                "普通命名类 Bar 不判定为 intermediary");
        TestSuite.recordCheck(!registry.isIntermediaryName("net.minecraft.client.gui.screen.Screen"),
                "named 屏幕类全名不判定为 intermediary");
        TestSuite.recordCheck(!registry.isIntermediaryName(null), "null 类名不判定为 intermediary");
    }

    // ------------------------------------------------------------------
    // 4. ModClassLoader 父委派翻译路径：合成父加载器提供 obf 类
    // ------------------------------------------------------------------

    private static void checkClassLoaderTranslationPath() throws Exception {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));

            // 合成 obf 类：内部名 aaa（二进制名 aaa），由父加载器定义
            Map<String, byte[]> defs = new HashMap<>();
            defs.put("aaa", syntheticObfClass("aaa"));
            ByteClassLoader parent = new ByteClassLoader(ModLoader.class.getClassLoader(), defs);

            ModClassLoader loader = new ModClassLoader("mapping-probe", new URL[0], parent,
                    registry.resolver());

            // intermediary 名经翻译加载到 obf 类
            Class<?> obfClass = loader.loadClass("net.minecraft.class_1");
            TestSuite.recordCheck("aaa".equals(obfClass.getName()),
                    "intermediary class_1 经翻译加载到 obf 类 aaa，实际 " + obfClass.getName());

            // 非 intermediary 模组名：不翻译，父加载器未命中抛 ClassNotFoundException
            boolean modClassNotFound = false;
            try {
                loader.loadClass("com.example.ProbeMod");
            } catch (ClassNotFoundException e) {
                modClassNotFound = true;
            }
            TestSuite.recordCheck(modClassNotFound, "非 intermediary 模组名未被翻译，按 ClassNotFound 抛出");

            // intermediary 翻译未命中：抛 ClassNotFoundException
            boolean missNotFound = false;
            try {
                loader.loadClass("net.minecraft.class_999");
            } catch (ClassNotFoundException e) {
                missNotFound = true;
            }
            TestSuite.recordCheck(missNotFound, "未命中 intermediary 类名抛 ClassNotFoundException");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 合成字节码与工具
    // ------------------------------------------------------------------

    private static byte[] syntheticObfClass(String internalName) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internalName, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** 按内部名定义合成字节码类的父加载器。 */
    private static final class ByteClassLoader extends ClassLoader {
        private final Map<String, byte[]> defs;

        private ByteClassLoader(ClassLoader parent, Map<String, byte[]> defs) {
            super(parent);
            this.defs = defs;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] bytes = defs.get(name.replace('.', '/'));
            if (bytes == null) {
                throw new ClassNotFoundException(name);
            }
            return defineClass(name, bytes, 0, bytes.length);
        }
    }

    private static boolean throwsParse(String text) {
        try {
            TinyV2Parser.parse(text);
            return false;
        } catch (ModParseException e) {
            return true;
        }
    }
}
