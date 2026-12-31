package io.weloader.test;

import io.weloader.core.compat.ReflectionMapping;
import io.weloader.core.compat.mixin.BindingSnapshot;
import io.weloader.core.compat.mixin.InjectSpecInput;
import io.weloader.core.compat.mixin.MixinCompatAdapter;
import io.weloader.core.compat.mixin.MixinSpec;
import io.weloader.core.compat.mixin.MixinSpecParser;
import io.weloader.integrate.weave.WeaveAdapter;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import io.weloader.test.fixture.DemoMethodHolder;
import io.weloader.test.fixture.DemoObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 反射边界 intermediary 名翻译收口离线断言（本轨 A 轨）。
 *
 * <p>全部使用合成 tiny v2 夹具与合成字节码符号：不加载真实 MC 类、不读取真实映射 blob、
 * 不联网。覆盖：内部名 / 二进制名 / 描述符翻译，字段方法名按 owner+descriptor 隔离查表，
 * 空注册表恒等，非 intermediary（模组自有包、{@code java/*}、门面包）保留原名；
 * Mixin 目标经解析器翻译为 obf 内部名并进入适配器快照，快照保留原始展示名；
 * 反射枚举辅助在普通夹具类上正常枚举。</p>
 *
 * <p>命名段边界：只验证 intermediary ↔ obf 段；named ↔ obf 联接属 C 类缺口，不在本轮冒充已验。</p>
 */
public final class ReflectionMappingChecks {

    private ReflectionMappingChecks() {
    }

    private static final String C1 = "net/minecraft/class_1";
    private static final String C2 = "net/minecraft/class_2";

    /** 合成 tiny v2 夹具：official(obf) ↔ intermediary，含方法 / 字段与描述符隔离样本。 */
    private static final String FIXTURE_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c aaa " + C1 + "\n"
            + "\tm ()V methodA methodB\n"
            + "\tf Laaa; fieldA fieldB\n"
            + "\tf I sharedOff inB\n"
            + "c bbb " + C2 + "\n";

    public static void run() throws Exception {
        checkTranslationWithFixture();
        checkEmptyRegistryIdentity();
        checkMixinTargetTranslation();
        checkSafeEnumeration();
    }

    // ------------------------------------------------------------------
    // 1. 注入合成夹具：内部名 / 二进制名 / 描述符 / 字段方法名翻译与隔离
    // ------------------------------------------------------------------

    private static void checkTranslationWithFixture() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));

            TestSuite.recordCheck(registry.isAvailable(), "夹具注入后注册表 isAvailable 为 true");

            // 内部名翻译
            TestSuite.recordCheck("aaa".equals(ReflectionMapping.translateInternal(C1)),
                    C1 + " 内部名 → obf aaa，实际 " + ReflectionMapping.translateInternal(C1));
            TestSuite.recordCheck("bbb".equals(ReflectionMapping.translateInternal(C2)),
                    C2 + " 内部名 → obf bbb，实际 " + ReflectionMapping.translateInternal(C2));
            TestSuite.recordCheck("com/example/Foo".equals(ReflectionMapping.translateInternal("com/example/Foo")),
                    "模组自有包 com/example/Foo 恒等保留");
            TestSuite.recordCheck("java/lang/String".equals(ReflectionMapping.translateInternal("java/lang/String")),
                    "java/* 类恒等保留");
            TestSuite.recordCheck("net/neoforged/bus/api/Event".equals(
                            ReflectionMapping.translateInternal("net/neoforged/bus/api/Event")),
                    "门面包 net/neoforged/bus/api/Event 恒等保留");
            TestSuite.recordCheck("net/minecraft/class_999".equals(
                            ReflectionMapping.translateInternal("net/minecraft/class_999")),
                    "未命中 intermediary 内部名恒等保留");

            // 二进制名翻译
            TestSuite.recordCheck("aaa".equals(ReflectionMapping.translateBinary("net.minecraft.class_1")),
                    "二进制名 net.minecraft.class_1 → obf aaa，实际 "
                            + ReflectionMapping.translateBinary("net.minecraft.class_1"));
            TestSuite.recordCheck("com.example.Foo".equals(ReflectionMapping.translateBinary("com.example.Foo")),
                    "二进制名 com.example.Foo 恒等保留");

            // 描述符翻译：对象类型、数组类型、原始类型与模组自有类型隔离
            String descriptor = "(L" + C1 + ";Lcom/example/Foo;I)V";
            TestSuite.recordCheck("(Laaa;Lcom/example/Foo;I)V".equals(ReflectionMapping.translateDescriptor(descriptor)),
                    "方法描述符对象类型翻译: " + ReflectionMapping.translateDescriptor(descriptor));
            TestSuite.recordCheck("[Lbbb;".equals(ReflectionMapping.translateDescriptor("[L" + C2 + ";")),
                    "数组描述符元素类型翻译: " + ReflectionMapping.translateDescriptor("[L" + C2 + ";"));
            TestSuite.recordCheck("()V".equals(ReflectionMapping.translateDescriptor("()V")),
                    "纯原始类型描述符恒等保留");

            // 方法 / 字段名按 owner + descriptor 隔离查表；未命中保留原名
            TestSuite.recordCheck("methodA".equals(ReflectionMapping.methodName(C1, "()V", "methodB")),
                    "方法 " + C1 + "/()V/methodB → methodA，实际 "
                            + ReflectionMapping.methodName(C1, "()V", "methodB"));
            TestSuite.recordCheck("fieldA".equals(ReflectionMapping.fieldName(C1, "Laaa;", "fieldB")),
                    "字段 " + C1 + "/Laaa;/fieldB → fieldA，实际 "
                            + ReflectionMapping.fieldName(C1, "Laaa;", "fieldB"));
            TestSuite.recordCheck("sharedOff".equals(ReflectionMapping.fieldName(C1, "I", "inB")),
                    "字段按描述符 I 隔离定位: " + C1 + "/I/inB → sharedOff，实际 "
                            + ReflectionMapping.fieldName(C1, "I", "inB"));
            TestSuite.recordCheck("missingMethod".equals(ReflectionMapping.methodName(C1, "()V", "missingMethod")),
                    "未命中方法名保留原名");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 2. 空注册表：intermediary 名 / 描述符 / 二进制名全部恒等保留，不抛异常
    // ------------------------------------------------------------------

    private static void checkEmptyRegistryIdentity() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyMappings.empty());
            TestSuite.recordCheck(!registry.isAvailable(), "空注册表探针 isAvailable 为 false");
            TestSuite.recordCheck(C1.equals(ReflectionMapping.translateInternal(C1)),
                    "空注册表 intermediary 内部名恒等保留");
            TestSuite.recordCheck(("(L" + C1 + ";I)V").equals(
                            ReflectionMapping.translateDescriptor("(L" + C1 + ";I)V")),
                    "空注册表描述符内 intermediary 类型恒等保留");
            TestSuite.recordCheck("net.minecraft.class_1".equals(
                            ReflectionMapping.translateBinary("net.minecraft.class_1")),
                    "空注册表 intermediary 二进制名恒等保留");
            TestSuite.recordCheck("com.example.Foo".equals(ReflectionMapping.translateBinary("com.example.Foo")),
                    "空注册表非 intermediary 二进制名恒等保留");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 3. Mixin 目标翻译：解析器归一化翻译，适配器 TargetMatcher 与快照使用 obf 内部名，
    //    快照方法名 / 描述符保留原始展示名。
    // ------------------------------------------------------------------

    private static void checkMixinTargetTranslation() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));

            TestSuite.recordCheck("aaa".equals(MixinSpecParser.normalizeTarget("net.minecraft.class_1")),
                    "Mixin 点分 intermediary 目标归一化为 obf 内部名 aaa，实际 "
                            + MixinSpecParser.normalizeTarget("net.minecraft.class_1"));
            TestSuite.recordCheck("probe/mixin/TargetPojo".equals(
                            MixinSpecParser.normalizeTarget("probe/mixin/TargetPojo")),
                    "非 intermediary Mixin 目标恒等保留");

            List<InjectSpecInput> inputs = new ArrayList<>();
            inputs.add(new InjectSpecInput("methodB", "()L" + C1 + ";", "HEAD", null));
            MixinSpec spec = MixinSpecParser.parse("probe/mixin/MixinProbe",
                    "net.minecraft.class_1", inputs);

            WeaveAdapter adapter = new WeaveAdapter();
            MixinCompatAdapter compat = new MixinCompatAdapter(adapter);
            compat.register(spec);

            TestSuite.recordCheck(adapter.registrationCount() == 1,
                    "适配器登记一条 interceptor 绑定，实际 " + adapter.registrationCount());

            List<BindingSnapshot> bindings = compat.bindings();
            TestSuite.recordCheck(bindings.size() == 1, "快照保留一条绑定记录，实际 " + bindings.size());
            if (bindings.size() == 1) {
                BindingSnapshot snapshot = bindings.get(0);
                TestSuite.recordCheck("aaa".equals(snapshot.targetInternalName()),
                        "快照目标内部名为 obf aaa，实际 " + snapshot.targetInternalName());
                TestSuite.recordCheck("methodB".equals(snapshot.methodName()),
                        "快照方法名保留原始展示名 methodB，实际 " + snapshot.methodName());
                TestSuite.recordCheck(("()L" + C1 + ";").equals(snapshot.descriptor()),
                        "快照描述符保留原始展示名，实际 " + snapshot.descriptor());
            }
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 4. 反射枚举辅助：普通夹具类上方法 / 字段枚举正常返回，不空转不误报。
    // ------------------------------------------------------------------

    private static void checkSafeEnumeration() {
        Method[] methods = ReflectionMapping.safeMethods(DemoMethodHolder.class);
        boolean hasFactory = false;
        for (Method m : methods) {
            if ("factory".equals(m.getName())) {
                hasFactory = true;
            }
        }
        TestSuite.recordCheck(methods.length >= 1 && hasFactory,
                "safeMethods 枚举到 DemoMethodHolder#factory，实际 " + methods.length + " 条");

        Field[] fields = ReflectionMapping.safeFields(DemoObject.class);
        boolean hasInstance = false;
        for (Field f : fields) {
            if ("INSTANCE".equals(f.getName())) {
                hasInstance = true;
            }
        }
        TestSuite.recordCheck(hasInstance, "safeFields 枚举到 DemoObject#INSTANCE");
    }
}
