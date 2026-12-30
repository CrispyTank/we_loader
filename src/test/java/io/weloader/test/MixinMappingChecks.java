package io.weloader.test;

import io.weloader.core.compat.mixin.BindingSnapshot;
import io.weloader.core.compat.mixin.InjectPoint;
import io.weloader.core.compat.mixin.InjectSpecInput;
import io.weloader.core.compat.mixin.MixinCompatAdapter;
import io.weloader.core.compat.mixin.MixinSpec;
import io.weloader.core.compat.mixin.MixinSpecParser;
import io.weloader.exception.ModParseException;
import io.weloader.integrate.weave.WeaveAdapter;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import weave.intercept.HookKind;
import weave.registration.MixinPhase;

import java.util.ArrayList;
import java.util.List;

/**
 * Mixin 兼容子集与 intermediary tiny v2 解析器离线断言（分包）。
 *
 * <p>全部用合成夹具：不加载真实 MC 类、不放置真实映射样本；Mixin 绑定仅登记到既有
 * weave 接缝，tiny 文本为自造虚构符号。真实 MC 类注入与 named 段联接属运行时边界。</p>
 */
public final class MixinMappingChecks {

    private MixinMappingChecks() {
    }

    public static void run() {
        checkMixinCompatRegistration();
        checkMixinRejection();
        checkTinyMappings();
        checkTinyRejection();
    }

    // ------------------------------------------------------------------
    // Mixin 兼容子集
    // ------------------------------------------------------------------

    private static void checkMixinCompatRegistration() {
        WeaveAdapter adapter = new WeaveAdapter();
        MixinCompatAdapter compat = new MixinCompatAdapter(adapter);

        List<InjectSpecInput> inputs = new ArrayList<>();
        inputs.add(new InjectSpecInput("hello", "()Ljava/lang/String;", "HEAD", null));
        inputs.add(new InjectSpecInput("hello", "()V", "RETURN", null));

        MixinSpec spec = MixinSpecParser.parse("probe/mixin/MixinTargetPojo",
                "probe/mixin/TargetPojo", inputs);
        compat.register(spec);

        TestSuite.recordCheck(adapter.registrationCount() == 2,
                "Mixin 子集登记两条 interceptor 绑定，实际 " + adapter.registrationCount());

        List<BindingSnapshot> bindings = compat.bindings();
        TestSuite.recordCheck(bindings.size() == 2, "快照保留两条绑定记录，实际 " + bindings.size());

        if (bindings.size() >= 2) {
            BindingSnapshot head = bindings.get(0);
            TestSuite.recordCheck("probe/mixin/TargetPojo".equals(head.targetInternalName()),
                    "HEAD 绑定目标内部名正确: " + head.targetInternalName());
            TestSuite.recordCheck("hello".equals(head.methodName()), "HEAD 绑定方法名正确");
            TestSuite.recordCheck("()Ljava/lang/String;".equals(head.descriptor()),
                    "HEAD 绑定描述符正确: " + head.descriptor());
            TestSuite.recordCheck(head.at() == InjectPoint.HEAD, "HEAD 注入点为 HEAD");
            TestSuite.recordCheck(head.phase() == MixinPhase.BEFORE_TARGET,
                    "HEAD 派生阶段 BEFORE_TARGET，实际 " + head.phase());
            TestSuite.recordCheck(head.hookKind() == HookKind.HEAD, "HEAD 派生 HookKind.HEAD");

            BindingSnapshot ret = bindings.get(1);
            TestSuite.recordCheck("()V".equals(ret.descriptor()), "RETURN 绑定描述符正确: " + ret.descriptor());
            TestSuite.recordCheck(ret.at() == InjectPoint.RETURN, "RETURN 注入点为 RETURN");
            TestSuite.recordCheck(ret.phase() == MixinPhase.AFTER_TARGET,
                    "RETURN 派生阶段 AFTER_TARGET，实际 " + ret.phase());
            TestSuite.recordCheck(ret.hookKind() == HookKind.RETURN_MODIFY,
                    "RETURN 派生 HookKind.RETURN_MODIFY");
        }
    }

    private static void checkMixinRejection() {
        // 目标为空
        TestSuite.recordCheck(throwsParse(() -> MixinSpecParser.parse("com/x/Mixin", " ", new ArrayList<>())),
                "空 Mixin 目标被拒绝");

        // 未知注入点
        TestSuite.recordCheck(throwsParse(() -> MixinSpecParser.parseInjection(
                "hello", "()V", "INVOKE", null)), "未知 @At 注入点被拒绝");

        // 未知阶段
        TestSuite.recordCheck(throwsParse(() -> MixinSpecParser.parseInjection(
                "hello", "()V", "HEAD", "DURING_TARGET")), "未知阶段名被拒绝");

        // 描述符为空
        TestSuite.recordCheck(throwsParse(() -> MixinSpecParser.parseInjection(
                "hello", " ", "HEAD", null)), "空方法描述符被拒绝");
    }

    // ------------------------------------------------------------------
    // tiny v2 解析器
    // ------------------------------------------------------------------

    private static final String SYNTHETIC_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c aaa class_1\n"
            + "\tf Laaa; fieldA fieldB\n"
            + "\tf Laaa; dupField dupA\n"
            + "\tf I dupField dupB\n"
            + "\tm ()V methodA methodB\n"
            + "c bbb class_2\n"
            + "\tf Lbbb; fieldC fieldD\n"
            + "\tm ()I methodC methodD\n";

    private static void checkTinyMappings() {
        TinyMappings mappings = TinyV2Parser.parse(SYNTHETIC_TINY);
        IntermediaryResolver resolver = new IntermediaryResolver(mappings);

        TestSuite.recordCheck(mappings.classCount() == 2, "解析出两个类条目，实际 " + mappings.classCount());
        TestSuite.recordCheck(mappings.fieldCount() == 4, "解析出四个字段条目，实际 " + mappings.fieldCount());
        TestSuite.recordCheck(mappings.methodCount() == 2, "解析出两个方法条目，实际 " + mappings.methodCount());

        // 类双向
        TestSuite.recordCheck("aaa".equals(resolver.intermediaryToObf("class_1")),
                "class_1 → obf aaa，实际 " + resolver.intermediaryToObf("class_1"));
        TestSuite.recordCheck("class_1".equals(resolver.obfToIntermediary("aaa")),
                "aaa → intermediary class_1，实际 " + resolver.obfToIntermediary("aaa"));
        TestSuite.recordCheck("bbb".equals(resolver.intermediaryToObf("class_2")), "class_2 → obf bbb");
        TestSuite.recordCheck("class_2".equals(resolver.obfToIntermediary("bbb")), "bbb → intermediary class_2");

        // 字段双向
        TestSuite.recordCheck("fieldB".equals(resolver.fieldObfToIntermediary("aaa", "Laaa;", "fieldA")),
                "字段 aaa/Laaa;/fieldA → fieldB");
        TestSuite.recordCheck("fieldA".equals(resolver.fieldIntermediaryToObf("class_1", "Laaa;", "fieldB")),
                "字段 class_1/Laaa;/fieldB → fieldA");
        TestSuite.recordCheck("fieldD".equals(resolver.fieldObfToIntermediary("bbb", "Lbbb;", "fieldC")),
                "字段 bbb/Lbbb;/fieldC → fieldD");

        // 描述符区分：同名字段靠描述符隔离
        TestSuite.recordCheck("dupA".equals(resolver.fieldObfToIntermediary("aaa", "Laaa;", "dupField")),
                "同名字段按描述符 Laaa; 解析为 dupA");
        TestSuite.recordCheck("dupB".equals(resolver.fieldObfToIntermediary("aaa", "I", "dupField")),
                "同名字段按描述符 I 解析为 dupB");

        // 方法双向
        TestSuite.recordCheck("methodB".equals(resolver.methodObfToIntermediary("aaa", "()V", "methodA")),
                "方法 aaa/()V/methodA → methodB");
        TestSuite.recordCheck("methodA".equals(resolver.methodIntermediaryToObf("class_1", "()V", "methodB")),
                "方法 class_1/()V/methodB → methodA");
        TestSuite.recordCheck("methodD".equals(resolver.methodObfToIntermediary("bbb", "()I", "methodC")),
                "方法 bbb/()I/methodC → methodD");

        // 未命中返回 null
        TestSuite.recordCheck(resolver.intermediaryToObf("class_999") == null, "未知类 intermediary 未命中返回 null");
        TestSuite.recordCheck(resolver.obfToIntermediary("zzz") == null, "未知类 obf 未命中返回 null");
        TestSuite.recordCheck(resolver.fieldObfToIntermediary("aaa", "Laaa;", "missingField") == null,
                "未知字段未命中返回 null");
        TestSuite.recordCheck(resolver.methodIntermediaryToObf("class_1", "()V", "missingMethod") == null,
                "未知方法未命中返回 null");
    }

    private static void checkTinyRejection() {
        // 未知头行
        TestSuite.recordCheck(throwsParse(() -> TinyV2Parser.parse("v1 1 0 official intermediary\n")),
                "未知头行被拒绝");

        // 未知行类型
        TestSuite.recordCheck(throwsParse(() -> TinyV2Parser.parse(
                "tiny 2 0 official intermediary\nc aaa class_1\n\tx ()V foo bar\n")),
                "未知行类型被拒绝");

        // 字段缺少所属类
        TestSuite.recordCheck(throwsParse(() -> TinyV2Parser.parse(
                "tiny 2 0 official intermediary\n\tf Laaa; fieldA fieldB\n")),
                "无所属类的字段行被拒绝");

        // 空文本
        TestSuite.recordCheck(throwsParse(() -> TinyV2Parser.parse("   ")), "空映射文本被拒绝");
    }

    // ------------------------------------------------------------------

    private static boolean throwsParse(Runnable action) {
        try {
            action.run();
            return false;
        } catch (ModParseException e) {
            return true;
        }
    }
}
