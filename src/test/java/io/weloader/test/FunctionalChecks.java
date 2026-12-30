package io.weloader.test;

import io.weloader.bootstrap.AgentRuntime;
import io.weloader.core.aw.AccessWidenerEntry;
import io.weloader.core.aw.AccessWidenerModel;
import io.weloader.core.aw.AccessWidenerParser;
import io.weloader.core.aw.AccessWidenerTransformer;
import io.weloader.core.aw.AwRewriteAction;
import io.weloader.core.compat.kotlin.FlkAdapterRegistry;
import io.weloader.core.compat.kotlin.KotlinModuleVisibility;
import io.weloader.core.compat.kotlin.KotlinSuspendSeam;
import io.weloader.core.compat.kotlin.NeoKotlinAdapterSeam;
import io.weloader.inject.jvm.RetransformSeam;
import io.weloader.mod.ModContainer;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSource;
import io.weloader.resolve.VersionRange;
import io.weloader.ui.ModMenuViewModel;
import io.weloader.ui.ModViewEntry;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.SemanticVersion;
import net.fabricmc.loader.api.metadata.VersionPredicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.List;

/**
 * 功能项收口轮断言：版本谓词（OR/预发布/通配主版本/边界）、AW 改写接缝、Kotlin-FLK 遗留、
 * retransform 接缝、面板图标素材。无头不可验项按 BLOCKED-on-real-MC 标注，不冒充已落地。
 */
public final class FunctionalChecks {
    private FunctionalChecks() {
    }

    public static void run() throws Exception {
        checkVersionPredicates();
        checkAccessWidenerActions();
        checkKotlinSeams();
        checkRetransformSeam();
        checkPanelIcons();
    }

    // ---------- 1. 版本谓词 ----------

    private static void checkVersionPredicates() throws Exception {
        TestSuite.recordCheck(VersionRange.matches("1.2.* || 2.*", "1.2.7"), "OR 备选命中左支通配段");
        TestSuite.recordCheck(VersionRange.matches("1.2.* || 2.*", "2.0.0"), "OR 备选命中右支主版本通配");
        TestSuite.recordCheck(!VersionRange.matches("1.2.* || 2.*", "0.9.0"), "OR 备选两支均不命中");

        TestSuite.recordCheck(VersionRange.matches(">=1.0.0 <1.5.0 || >=2.0.0", "1.2.0"),
                "AND 组 + OR 备选：左组命中");
        TestSuite.recordCheck(VersionRange.matches(">=1.0.0 <1.5.0 || >=2.0.0", "2.1.0"),
                "AND 组 + OR 备选：右组命中");
        TestSuite.recordCheck(!VersionRange.matches(">=1.0.0 <1.5.0 || >=2.0.0", "1.6.0"),
                "AND 组 + OR 备选：两组均不命中");

        // 通配主版本：1.* 覆盖同主版本任意次补丁
        TestSuite.recordCheck(VersionRange.matches("1.*", "1.9.9"), "主版本通配 1.* 命中同主版本");
        TestSuite.recordCheck(!VersionRange.matches("1.*", "2.0.0"), "主版本通配 1.* 不命中主版本跃升");
        TestSuite.recordCheck(VersionRange.matches("1.2.*", "1.2.3"), "次版本通配 1.2.* 保留");

        // 预发布次序：正式版高于预发布；预发布按点分 token 比较
        TestSuite.recordCheck(VersionRange.matches("1.0.0", "1.0.0"), "精确版本相等命中");
        TestSuite.recordCheck(!VersionRange.matches(">=1.0.0", "1.0.0-beta"),
                ">= 正式版边界不含同号预发布");
        TestSuite.recordCheck(VersionRange.matches(">=1.0.0-beta", "1.0.0-beta.1"),
                "预发布基线命中更高预发布 token");
        TestSuite.recordCheck(!VersionRange.matches(">=1.0.0-beta", "1.0.0-alpha"),
                "预发布基线不命中更低预发布 token");
        TestSuite.recordCheck(VersionRange.matches("<=1.0.0", "1.0.0-beta"),
                "<= 正式版上界含同号预发布");

        SemanticVersion pre = SemanticVersion.parse("1.0.0-beta");
        SemanticVersion release = SemanticVersion.parse("1.0.0");
        TestSuite.recordCheck(pre.compareTo(release) < 0, "语义门面：预发布低于正式版");
        TestSuite.recordCheck(SemanticVersion.parse("1.0.0-alpha").compareTo(SemanticVersion.parse("1.0.0-beta")) < 0,
                "语义门面：alpha 低于 beta");

        // 开闭区间边界
        TestSuite.recordCheck(VersionRange.matches("[1.0.0,2.0.0]", "1.0.0"), "闭区间含下界");
        TestSuite.recordCheck(VersionRange.matches("[1.0.0,2.0.0]", "2.0.0"), "闭区间含上界");
        TestSuite.recordCheck(!VersionRange.matches("(1.0.0,2.0.0)", "1.0.0"), "开区间不含下界");
        TestSuite.recordCheck(!VersionRange.matches("(1.0.0,2.0.0)", "2.0.0"), "开区间不含上界");

        // 构建元数据 + 本层剥离忽略（排序细则待复核，不编造）
        TestSuite.recordCheck(VersionRange.matches("1.0.0", "1.0.0+build.1"),
                "构建元数据不参与相等比较（忽略 +build，细则待复核）");
        TestSuite.recordCheck(VersionRange.matches("1.0.0+build.2", "1.0.0"),
                "谓词带构建元数据、版本不带：忽略构建元数据仍相等");
        TestSuite.recordCheck(VersionRange.matches("1.0.0+build.2", "1.0.0+build.9"),
                "两侧构建元数据不同不参与次序比较，视为相等");

        // 预发布数值 token：前导零归一为数值，超长数值按大整数比较
        TestSuite.recordCheck(VersionRange.matches("1.0.0-1", "1.0.0-01"),
                "预发布数值 token 前导零与等值数值相等");
        TestSuite.recordCheck(VersionRange.matches(">=1.0.0-2", "1.0.0-10"),
                "预发布数值 token 按数值比较：2 ≤ 10 满足 >= 基线");
        TestSuite.recordCheck(!VersionRange.matches(">=1.0.0-10", "1.0.0-2"),
                "预发布数值 token 反向：2 < 10 不满足 >= 基线");
        TestSuite.recordCheck(VersionRange.matches(">=1.0.0-2",
                "1.0.0-100000000000000000000000"),
                "超长预发布数值按大整数比较，不回落词法");
        TestSuite.recordCheck(SemanticVersion.parse("1.0.0-01").compareTo(SemanticVersion.parse("1.0.0-1")) == 0,
                "语义门面：预发布前导零数值相等");
        TestSuite.recordCheck(SemanticVersion.parse("1.0.0-10").compareTo(SemanticVersion.parse("1.0.0-2")) > 0,
                "语义门面：预发布数值 10 > 2");
        TestSuite.recordCheck(SemanticVersion.parse("1.0.0-1").compareTo(SemanticVersion.parse("1.0.0-alpha")) < 0,
                "SemVer：纯数字预发布标识优先级低于字母标识");
        TestSuite.recordCheck(!VersionRange.matches(">=1.0.0-alpha", "1.0.0-1"),
                "混合标识：数字标识 1 低于字母 alpha，不满足 >=alpha 基线");
        TestSuite.recordCheck(VersionRange.matches(">=1.0.0-1", "1.0.0-alpha"),
                "混合标识：字母 alpha 高于数字 1，满足 >=1 基线");

        // 互嵌通配：通配段之后再写固定段为非法谓词
        TestSuite.recordCheck(VersionRange.explain("1.*.3", "1.0.3") != null,
                "通配段后写固定段 1.*.3 判为非法谓词");
        TestSuite.recordCheck(VersionRange.explain("1.2.*.3", "1.2.0.3") != null,
                "互嵌通配 1.2.*.3 判为非法谓词");
        TestSuite.recordCheck(VersionRange.matches("1.2.*", "1.2.3"),
                "尾部通配 1.2.* 仍合法（回归）");

        // 门面 OR 组合：谓词串内 || 与集合 OR 备选
        VersionPredicate orPredicate = VersionPredicate.parse(">=1.0.0 <1.5.0 || >=2.0.0");
        TestSuite.recordCheck(orPredicate.test(Version.of("1.2.0")), "门面 OR 谓词命中 1.2.0");
        TestSuite.recordCheck(!orPredicate.test(Version.of("1.6.0")), "门面 OR 谓词不命中 1.6.0");

        List<VersionPredicate> requirements = VersionPredicate.parse(List.of("1.0.0", "3.0.0"));
        ModDependency dep = new ModDependency(ModDependency.Kind.DEPENDS, "demo", requirements, List.of());
        TestSuite.recordCheck(dep.matches(Version.of("1.0.0")), "依赖谓词集合 OR：任一支命中即通过");
        TestSuite.recordCheck(!dep.matches(Version.of("2.0.0")), "依赖谓词集合 OR：两支均不命中");
        TestSuite.recordCheck(VersionPredicate.anyMatch(requirements, Version.of("3.0.0")),
                "集合 anyMatch OR 命中右支");
    }

    // ---------- 2. AW 改写接缝 ----------

    private static void checkAccessWidenerActions() {
        String good = "accessWidener v2 named\n"
                + "accessible class com/example/Foo\n"
                + "accessible field com/example/Foo fieldI Z\n"
                + "mutable field com/example/Foo fieldI Z\n"
                + "extendable method com/example/Foo m ()V\n";
        AccessWidenerModel model = AccessWidenerParser.parse(good);

        List<AwRewriteAction> actions = model.rewriteActions();
        TestSuite.recordCheck(actions.size() == 4, "AW 条目归并为四条改写动作");
        TestSuite.recordCheck(actions.get(0).kind() == AwRewriteAction.Kind.ADD_ACCESS,
                "accessible 类条目归并为 ADD_ACCESS");
        TestSuite.recordCheck(actions.get(1).kind() == AwRewriteAction.Kind.ADD_ACCESS,
                "accessible 字段条目归并为 ADD_ACCESS");
        TestSuite.recordCheck(actions.get(2).kind() == AwRewriteAction.Kind.REMOVE_RESTRICTION,
                "mutable 字段条目归并为 REMOVE_RESTRICTION");
        TestSuite.recordCheck(actions.get(3).kind() == AwRewriteAction.Kind.REMOVE_RESTRICTION,
                "extendable 方法条目归并为 REMOVE_RESTRICTION");

        AccessWidenerTransformer transformer = new AccessWidenerTransformer(model);
        byte[] original = syntheticFooClass();
        byte[] rewritten = transformer.transform("com/example/Foo", original,
                FunctionalChecks.class.getClassLoader());
        TestSuite.recordCheck(rewritten != null && rewritten.length > 0,
                "AW ASM 改写产出合法 class 字节");
        TestSuite.recordCheck(transformer.getTouchedOwners().size() == 1, "AW 接缝命中类留痕");

        List<AccessWidenerTransformer.ActionTrace> traces = transformer.getActionTraces();
        TestSuite.recordCheck(traces.size() == 4, "AW 动作留痕覆盖类/字段/方法三类");
        TestSuite.recordCheck(traces.stream().anyMatch(t -> t.target() == AccessWidenerEntry.TargetType.CLASS),
                "AW 留痕含类动作");
        TestSuite.recordCheck(traces.stream().anyMatch(t -> t.target() == AccessWidenerEntry.TargetType.FIELD),
                "AW 留痕含字段动作");
        TestSuite.recordCheck(traces.stream().anyMatch(t -> t.target() == AccessWidenerEntry.TargetType.METHOD),
                "AW 留痕含方法动作");
        TestSuite.recordCheck(!transformer.isRealBytecodeRewriteEnabled(),
                "真实 MC 类访问符改写未挂载（BLOCKED-on-real-MC）；ASM 改写路径仅合成目标离线可验");

        CapturedFlags after = captureFlags(rewritten);
        TestSuite.recordCheck((after.fieldAccess("fieldI", "Z") & Opcodes.ACC_PUBLIC) != 0,
                "AW accessible 字段提升为 public");
        TestSuite.recordCheck((after.fieldAccess("fieldI", "Z") & Opcodes.ACC_FINAL) == 0,
                "AW mutable 字段剥离 final");
        TestSuite.recordCheck((after.methodAccess("m", "()V") & Opcodes.ACC_PUBLIC) != 0,
                "AW extendable 方法提升为 public");
        TestSuite.recordCheck((after.methodAccess("m", "()V") & Opcodes.ACC_FINAL) == 0,
                "AW extendable 方法剥离 final");
        TestSuite.recordCheck((after.classAccess() & Opcodes.ACC_PUBLIC) != 0,
                "AW accessible 类提升为 public");

        // 改名动作预留接缝：当前语法不发射，动作模型可构造
        AwRewriteAction rename = AwRewriteAction.rename(
                AccessWidenerEntry.TargetType.METHOD, "com/example/Foo", "old", "()V", "new");
        TestSuite.recordCheck(rename.kind() == AwRewriteAction.Kind.RENAME_MEMBER, "RENAME_MEMBER 接缝动作可构造");
    }

    /** 合成一个含 private final 字段与 private 方法的最小 class，供 AW 改写前后比对。 */
    private static byte[] syntheticFooClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "com/example/Foo",
                null, "java/lang/Object", null);
        FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                "fieldI", "Z", null, null);
        fv.visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PRIVATE, "m", "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** 读取 class 字节，捕获类/字段/方法访问标志供断言。 */
    private static CapturedFlags captureFlags(byte[] bytes) {
        CapturedFlags out = new CapturedFlags();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature,
                              String superName, String[] interfaces) {
                out.classAccess = access;
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor,
                                           String signature, Object value) {
                out.fieldAccess(name, descriptor, access);
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                out.methodAccess(name, descriptor, access);
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }
        }, 0);
        return out;
    }

    /** 捕获的访问标志快照（测试探针，不对外暴露）。 */
    private static final class CapturedFlags {
        private int classAccess;
        private final java.util.Map<String, Integer> fields = new java.util.HashMap<>();
        private final java.util.Map<String, Integer> methods = new java.util.HashMap<>();

        int classAccess() {
            return classAccess;
        }

        void fieldAccess(String name, String descriptor, int access) {
            fields.put(name + descriptor, access);
        }

        int fieldAccess(String name, String descriptor) {
            return fields.getOrDefault(name + descriptor, 0);
        }

        void methodAccess(String name, String descriptor, int access) {
            methods.put(name + descriptor, access);
        }

        int methodAccess(String name, String descriptor) {
            return methods.getOrDefault(name + descriptor, 0);
        }
    }

    // ---------- 3. Kotlin / FLK 遗留 ----------

    private static void checkKotlinSeams() {
        // suspend 签名位识别（描述符层，不反射加载协程类）
        KotlinSuspendSeam.SuspendResult suspend = KotlinSuspendSeam.inspectDescriptor(
                "(ILkotlin/coroutines/Continuation;)Ljava/lang/Object;");
        TestSuite.recordCheck(suspend.suspend(), "suspend 描述符含 Continuation 尾参识别为挂起入口");
        KotlinSuspendSeam.SuspendResult normal = KotlinSuspendSeam.inspectDescriptor("(I)V");
        TestSuite.recordCheck(!normal.suspend(), "普通方法描述符不识别为挂起入口");
        TestSuite.recordCheck(!KotlinSuspendSeam.isSuspendExecutionEnabled(),
                "真实协程挂起/恢复未接入（BLOCKED-on-real-MC）");

        // FLK 语言适配器注册位
        TestSuite.recordCheck(FlkAdapterRegistry.isRegistered("kotlin"), "kotlin 适配器已登记到接缝位");
        TestSuite.recordCheck(FlkAdapterRegistry.get("kotlin") != null, "kotlin 适配器留痕含自研解析路径");
        TestSuite.recordCheck(!FlkAdapterRegistry.isExternalAdapterLoadingEnabled(),
                "外部/上游适配器类加载未接入（BLOCKED-on-real-MC）");

        // kotlinx 模块可见性
        TestSuite.recordCheck(KotlinModuleVisibility.isRuntimeBundled("kotlin-stdlib"),
                "kotlin-stdlib 运行时已打包可见");
        TestSuite.recordCheck(KotlinModuleVisibility.isRuntimeBundled("kotlinx-coroutines-core-jvm"),
                "coroutines-core 运行时已打包可见");
        TestSuite.recordCheck(KotlinModuleVisibility.classify("kotlin-reflect")
                .equals(KotlinModuleVisibility.VISIBILITY_BUILD_ONLY), "kotlin-reflect 仅构建期 vendor");
        TestSuite.recordCheck(KotlinModuleVisibility.classify("kotlinx-serialization-json")
                .equals(KotlinModuleVisibility.VISIBILITY_RESERVED), "其余 kotlinx 模块预留未打包");
        TestSuite.recordCheck(KotlinModuleVisibility.reservedModules().contains("kotlinx-atomicfu"),
                "预留清单含 kotlinx-atomicfu");

        // NeoForge Kotlin 适配占位
        NeoKotlinAdapterSeam.register("neoforge-kotlin-seam");
        TestSuite.recordCheck(!NeoKotlinAdapterSeam.isMounted(), "NeoForge Kotlin 适配器未真正挂载（BLOCKED-on-real-MC）");
        TestSuite.recordCheck(NeoKotlinAdapterSeam.getTraces().size() == 1, "NeoForge Kotlin 占位留痕");
    }

    // ---------- 4. retransformClasses 接缝 ----------

    private static void checkRetransformSeam() {
        AgentRuntime.attach(null);
        RetransformSeam.clearTraces();
        boolean executed = AgentRuntime.requestRetransformClasses(FunctionalChecks.class);
        TestSuite.recordCheck(!executed, "无 Instrumentation 时 retransform 不真实执行（BLOCKED-on-real-MC）");
        TestSuite.recordCheck(RetransformSeam.getTraces().size() == 1, "retransform 请求留痕一条");
        TestSuite.recordCheck(!RetransformSeam.getTraces().get(0).instrumentationAvailable(),
                "留痕标注 Instrumentation 缺失");

        RetransformSeam.requestRetransformByNames(List.of("com/example/Target"));
        TestSuite.recordCheck(RetransformSeam.getTraces().size() == 2, "按类名二次挂载请求留痕");
    }

    // ---------- 5. 面板图标素材 ----------

    private static void checkPanelIcons() throws Exception {
        // 盘点结论：仓库内可复用素材仅加载器自有图标（256/32 两张 PNG），已接入默认条目图标位；
        // 条目状态/分类专用图标（启用/禁用/搜索等）暂无素材，列入待补依赖，不冒充已完成。
        try (var stream = FunctionalChecks.class.getResourceAsStream(ModMenuViewModel.DEFAULT_ICON_RESOURCE)) {
            TestSuite.recordCheck(stream != null, "内置默认条目图标资源存在于类路径: "
                    + ModMenuViewModel.DEFAULT_ICON_RESOURCE);
        }

        ModMetadata meta = new ModMetadata.Builder()
                .source(ModSource.WE).id("icon-probe").name("图标探针")
                .version("1.0.0").authors("WE").description("")
                .build();
        ModContainer container = new ModContainer(meta, null, null);
        List<ModViewEntry> entries = ModMenuViewModel.build(List.of(container));
        TestSuite.recordCheck(entries.size() == 1, "图标探针视图条目产出");
        TestSuite.recordCheck(ModMenuViewModel.DEFAULT_ICON_RESOURCE.equals(entries.get(0).getIconPath()),
                "未声明图标的模组条目回落内置默认图标");

        ModMetadata custom = new ModMetadata.Builder()
                .source(ModSource.FABRIC).id("icon-custom").name("自定义图标探针")
                .version("1.0.0").authors("WE").description("")
                .iconPath("assets/icon.png")
                .build();
        List<ModViewEntry> customEntries = ModMenuViewModel.build(
                List.of(new ModContainer(custom, null, null)));
        TestSuite.recordCheck("assets/icon.png".equals(customEntries.get(0).getIconPath()),
                "模组声明的图标路径透传到视图条目");
    }
}
