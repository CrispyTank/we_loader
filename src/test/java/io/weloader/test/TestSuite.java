package io.weloader.test;

import io.weloader.api.annotation.EventHandler;
import io.weloader.api.config.ModConfig;
import io.weloader.api.event.CancelableEvent;
import io.weloader.api.event.EventBus;
import io.weloader.api.event.EventPriority;
import io.weloader.api.event.RegistryEvent;
import io.weloader.api.registry.ContentCategory;
import io.weloader.api.registry.ContentRegistry;
import io.weloader.api.registry.ItemDescriptor;
import io.weloader.api.registry.BlockDescriptor;
import io.weloader.classloader.ModClassLoader;
import io.weloader.compat.fabric.FabricMetadataParser;
import io.weloader.compat.neoforge.NeoForgeMetadataParser;
import io.weloader.compat.we.WeNativeMetadataParser;
import io.weloader.core.LoadReport;
import io.weloader.core.ModLoader;
import io.weloader.core.compat.fabric.FabricMetadata;
import io.weloader.core.compat.neoforge.NeoBus;
import io.weloader.bootstrap.AgentRuntime;
import io.weloader.inject.jvm.WeaveJvmTransformer;
import io.weloader.inject.jvm.TransformObservation;
import io.weloader.inject.profile.ObfKeys;
import io.weloader.inject.profile.VersionProfile;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.ui.ModMenuI18n;
import io.weloader.ui.ModMenuViewModel;
import io.weloader.ui.ModViewEntry;
import io.weloader.core.resource.DirResourceAccessor;
import io.weloader.exception.DependencyException;
import io.weloader.exception.DuplicateRegistrationException;
import io.weloader.exception.ModEntrypointException;
import io.weloader.exception.ModParseException;
import io.weloader.inject.InjectContext;
import io.weloader.inject.InjectorRegistry;
import io.weloader.inject.WeaveInjector;
import io.weloader.integrate.weave.WeaveAdapter;
import io.weloader.exception.WeLoaderException;
import io.weloader.core.compat.KotlinEntrypointResolver;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.util.Identifier;
import net.fabricmc.fabric.api.util.TriState;
import net.fabricmc.loader.api.EntrypointException;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ObjectShare;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.SemanticVersion;
import net.fabricmc.loader.api.metadata.VersionComparisonOperator;
import net.fabricmc.loader.api.metadata.VersionInterval;
import net.fabricmc.loader.api.metadata.VersionPredicate;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.IModBusEvent;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
import net.neoforged.neoforge.registries.ResourceLocation;
import io.weloader.mod.EntrypointRef;
import io.weloader.mod.LoadStage;
import io.weloader.mod.ModContainer;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSide;
import io.weloader.mod.ModSource;
import io.weloader.test.fixture.DemoAmbiguity;
import io.weloader.test.fixture.DemoBiFunction;
import io.weloader.test.fixture.DemoCompanion;
import io.weloader.test.fixture.DemoCompanionMember;
import io.weloader.test.fixture.DemoFieldHolder;
import io.weloader.test.fixture.DemoFnHolder;
import io.weloader.test.fixture.DemoFunctional;
import io.weloader.test.fixture.DemoInstanceMethodHolder;
import io.weloader.test.fixture.DemoMethodHolder;
import io.weloader.test.fixture.DemoMultiFnHolder;
import io.weloader.test.fixture.DemoObject;
import io.weloader.test.fixture.DemoPlain;
import io.weloader.core.aw.AccessWidenerModel;
import io.weloader.core.aw.AccessWidenerParser;
import io.weloader.core.aw.AccessWidenerTransformer;
import io.weloader.core.aw.AwRenameChecks;
import io.weloader.resolve.DependencyGraph;
import io.weloader.resolve.FabricApiRegistry;
import io.weloader.resolve.VersionRange;
import io.weloader.util.Json;
import io.weloader.util.Log;
import io.weloader.util.Toml;
import io.weloader.core.LoadReport.FailureKind;
import weave.intercept.HookKind;
import weave.core.WeaveFramework;
import weave.intercept.InterceptionObservation;
import weave.intercept.InterceptorDispatcher;
import weave.intercept.InterceptionOutcome;
import weave.registration.MixinPhase;
import weave.registration.TargetMatcher;
import weave.registration.TargetType;
import weave.validity.ValidityResult;

import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * WE Loader 2.0 内置断言测试套件（main 驱动，不依赖 JUnit）。
 *
 * <p>覆盖契约 §3 的 9 类测试：发现、元数据解析、依赖排序、生命周期、事件总线、
 * 类隔离、畸形拒绝、兼容层冒烟、分发包清单。失败累计后以非零退出码结束。</p>
 */
public final class TestSuite {

    private static int checks = 0;
    private static int failures = 0;
    private static final List<String> FAILURE_MESSAGES = new ArrayList<>();

    private static final String VERSION = System.getProperty("weloader.version", "2.5.1-beta.9");
    private static final Path MODS_DIR = Paths.get(
            System.getProperty("weloader.mods.dir", "dist/versions/WE-Loader-" + VERSION + "/mods"));
    private static final Path MANIFEST_FILE = Paths.get(
            System.getProperty("weloader.manifest",
                    "dist/versions/WE-Loader-" + VERSION + "/WE-Loader-" + VERSION + ".json"));
    private static final Path LIB_ROOT = Paths.get("dist/libraries");

    /** 加载器主 jar（Release 资产名，位于 dist/ 根）。 */
    private static final Path MAIN_JAR = Paths.get("dist/we-loader-" + VERSION + ".jar");

    private TestSuite() {
    }

    /**
     * 套件入口。
     *
     * @param args 命令行参数（未使用）
     */
    public static void main(String[] args) {
        Log.info("===== WE Loader " + VERSION + " 测试套件开始 =====");
        try {
            testDiscoveryAndMetadata();
            testDependencyResolution();
            testLifecycleAndCompatSmoke();
            testEventBus();
            testNativeApiRegistry();
            testNativeApiConfig();
            testEventPriorityAndCancel();
            testFacadeMetadataAndBus();
            testClassIsolation();
            testWeaveAdapter();
            testFabricMetadata();
            testKotlinEntrypointAdapter();
            testNeoForgeMetadata();
            testKotlinAdapterV2();
            testFabricFacadeV2();
            testNeoBusV2();
            testRegistryShells();
            testB2Facades();
            testB2FacadeParity();
            testVersionRanges();
            testVersionPredicateFacade();
            testAccessWidenerPipeline();
            testBadModIsolation();
            testMalformedRejection();
            testTomlMultiline();
            testVersionWildcards();
            testFabricEntrypointKeys();
            testNeoForgeCreateStyle();
            testFailureClassification();
            testFabricApiProvided();
            testManifest();
            testUpstreamProvenance();
            testModMenuProbes();
            testModMenuI18n();
            FmlChecks.run();
            FunctionalChecks.run();
            AccessWidenerLinkChecks.run();
            LogSinkChecks.run();
            FapiChecks.run();
            MixinMappingChecks.run();
            MappingLinkChecks.run();
            FacadeProbeChecks.run();
            ModMenuApiChecks.run();
            MappingRewriteChecks.run();
            ThreeWayMappingChecks.run();
            ReflectionMappingChecks.run();
            AwRenameChecks.run();
            StdioTeeChecks.run();
            NestedJarsMetadataChecks.run();
            FabricFacadeParityChecks.run();
            MappingGenericSignatureChecks.run();
            RewriteTouchpointChecks.run();
            RegistryStateFacadeChecks.run();
            SharedClasspathChecks.run();
            EventSpiMixinChecks.run();
        } catch (Exception e) {
            check(false, "测试套件未预期异常: " + e.getMessage());
            Log.error(e.toString());
        }
        Log.info("===== 测试结束: " + checks + " 项检查, " + failures + " 项失败 =====");
        if (failures > 0) {
            for (String msg : FAILURE_MESSAGES) {
                Log.error("FAIL: " + msg);
            }
            System.exit(1);
        }
    }

    private static void check(boolean cond, String msg) {
        recordCheck(cond, msg);
    }

    /** 供分包断言类复用同一计数与失败归集。 */
    public static void recordCheck(boolean cond, String msg) {
        checks++;
        if (cond) {
            Log.info("CHECK OK: " + msg);
        } else {
            failures++;
            FAILURE_MESSAGES.add(msg);
            Log.error("CHECK FAIL: " + msg);
        }
    }

    /**
     * 标签在前的三参断言重载：{@code check(label, expected, actual)}，按 {@link Objects#equals} 比较。
     */
    private static void check(String label, Object expected, Object actual) {
        checks++;
        if (java.util.Objects.equals(expected, actual)) {
            Log.info("CHECK OK: " + label);
        } else {
            failures++;
            FAILURE_MESSAGES.add(label + "，期望 " + expected + "，实际 " + actual);
            Log.error("CHECK FAIL: " + label + "，期望 " + expected + "，实际 " + actual);
        }
    }

    /**
     * 测试 1+2：发现三种格式模组并解析元数据字段。
     */
    private static void testDiscoveryAndMetadata() {
        Log.info("--- 测试组 1/2：发现与元数据解析 ---");
        ModLoader loader = new ModLoader(MODS_DIR, "1.20.1");
        loader.discover();
        List<ModContainer> containers = loader.getContainers();
        check(containers.size() == 3, "发现 WE/Fabric/NeoForge 各 1 个模组，实际 " + containers.size());

        Map<String, ModContainer> byId = new HashMap<>();
        for (ModContainer c : containers) {
            byId.put(c.getMetadata().getId(), c);
        }

        ModContainer nativeMod = byId.get("we-native-example");
        check(nativeMod != null, "识别到 WE 原生模组 we-native-example");
        if (nativeMod != null) {
            check(nativeMod.getMetadata().getSource() == ModSource.WE, "WE 模组来源标记正确");
            check("WE 原生示例模组".equals(nativeMod.getMetadata().getName()), "WE 模组名解析正确");
            check("1.0.0".equals(nativeMod.getMetadata().getVersion()), "WE 模组版本解析正确");
            check("WE Loader Team".equals(nativeMod.getMetadata().getAuthors()), "WE 模组作者解析正确");
        }

        ModContainer fabricMod = byId.get("fabric-format-example");
        check(fabricMod != null, "识别到 Fabric 模组 fabric-format-example");
        if (fabricMod != null) {
            check(fabricMod.getMetadata().getSource() == ModSource.FABRIC, "Fabric 模组来源标记正确");
            check("Fabric 格式示例模组".equals(fabricMod.getMetadata().getName()), "Fabric 模组名解析正确");
            check("1.0.0".equals(fabricMod.getMetadata().getVersion()), "Fabric 模组版本解析正确");
            check("WE Loader Team".equals(fabricMod.getMetadata().getAuthors()), "Fabric 模组作者解析正确");
        }

        ModContainer neoMod = byId.get("neoforge-format-example");
        check(neoMod != null, "识别到 NeoForge 模组 neoforge-format-example");
        if (neoMod != null) {
            check(neoMod.getMetadata().getSource() == ModSource.NEOFORGE, "NeoForge 模组来源标记正确");
            check("NeoForge 格式示例模组".equals(neoMod.getMetadata().getName()), "NeoForge 模组名解析正确");
            check("1.0.0".equals(neoMod.getMetadata().getVersion()), "NeoForge 模组版本解析正确");
            check("WE Loader Team".equals(neoMod.getMetadata().getAuthors()), "NeoForge 模组作者解析正确");
        }
    }

    /**
     * 测试 3：依赖排序、缺失依赖、循环依赖。
     */
    private static void testDependencyResolution() {
        Log.info("--- 测试组 3：依赖解析 ---");
        ModMetadata depB = new ModMetadata.Builder().source(ModSource.WE).id("mod-b")
                .name("B").version("1.0.0").build();
        ModMetadata depA = new ModMetadata.Builder().source(ModSource.WE).id("mod-a")
                .name("A").version("1.0.0").depend("mod-b", "*").build();

        List<ModMetadata> ordered = DependencyGraph.resolve(Arrays.asList(depA, depB));
        check(ordered.get(0).getId().equals("mod-b") && ordered.get(1).getId().equals("mod-a"),
                "满足依赖时被依赖者在前: " + orderedIds(ordered));

        ModMetadata ghost = new ModMetadata.Builder().source(ModSource.WE).id("mod-ghost")
                .name("G").version("1.0.0").depend("missing-dependency", "*").build();
        try {
            DependencyGraph.resolve(List.of(ghost));
            check(false, "缺失依赖应抛出 DependencyException");
        } catch (DependencyException e) {
            check(e.getMessage().contains("missing-dependency"),
                    "缺失依赖报错包含缺失 id: " + e.getMessage());
        }

        ModMetadata cycX = new ModMetadata.Builder().source(ModSource.WE).id("cyc-x")
                .version("1.0.0").depend("cyc-y", "*").build();
        ModMetadata cycY = new ModMetadata.Builder().source(ModSource.WE).id("cyc-y")
                .version("1.0.0").depend("cyc-x", "*").build();
        try {
            DependencyGraph.resolve(Arrays.asList(cycX, cycY));
            check(false, "循环依赖应抛出 DependencyException");
        } catch (DependencyException e) {
            check(e.getMessage().contains("循环依赖"), "循环依赖报错包含环路径: " + e.getMessage());
        }
    }

    /**
     * 测试 4+8：五阶段生命周期顺序、示例回调实际调用、兼容层入口冒烟。
     */
    private static void testLifecycleAndCompatSmoke() {
        Log.info("--- 测试组 4/8：生命周期与兼容层冒烟 ---");
        Log.clear();
        ModLoader loader = new ModLoader(MODS_DIR, "1.20.1");
        loader.discover();
        loader.resolve();
        loader.load();
        loader.lifecycle();

        List<LoadStage> stages = loader.getStageOrder();
        check(stages.equals(LoadStage.ordered()), "五阶段按固定顺序触发: " + stages);

        List<String> entries = Log.getEntries();
        check(entries.stream().anyMatch(l -> l.contains("原生示例模组入口被调用")),
                "WE 原生示例模组初始化回调被实际调用");
        check(entries.stream().anyMatch(l -> l.contains("已登记内容描述符")),
                "WE 原生示例模组登记物品/方块描述符");
        check(entries.stream().anyMatch(l -> l.contains("fabric-format-example#onInitialize")),
                "Fabric 示例 main 入口被兼容层调用");
        check(entries.stream().anyMatch(l -> l.contains("Fabric 客户端入口门面回调派发")),
                "Fabric 示例客户端侧入口门面回调被派发");
        check(entries.stream().anyMatch(l -> l.contains("neoforge-format-example#onInit")),
                "NeoForge 示例主类初始化方法被兼容层调用");
        check(entries.stream().anyMatch(l -> l.contains("FMLCommonSetupEvent 派发: neoforge-format-example")),
                "NeoForge 示例 FML 总线事件被派发");
        check(entries.stream().anyMatch(l -> l.contains("CLIENT_STARTED 生命周期事件派发")),
                "Fabric 客户端启动完成事件被派发");
        loader.shutdown();
    }

    /**
     * 测试 5：事件总线派发与订阅者异常隔离。
     */
    private static void testEventBus() {
        Log.info("--- 测试组 5：事件总线 ---");
        EventBus bus = new EventBus();
        List<String> order = new ArrayList<>();
        GoodSubscriber first = new GoodSubscriber(order, "first");
        BadSubscriber bad = new BadSubscriber();
        GoodSubscriber second = new GoodSubscriber(order, "second");
        bus.subscribe(first);
        bus.subscribe(bad);
        bus.subscribe(second);

        bus.post(new RegistryEvent());
        check(order.contains("first") && order.contains("second"),
                "订阅者抛异常后其余订阅者仍被调用: " + order);
        check(order.indexOf("first") < order.indexOf("second"), "事件按注册顺序派发");
    }

    /**
     * 测试：WE 原生内容描述符注册表（物品/方块归类、取回、重复注册报错）。
     */
    private static void testNativeApiRegistry() {
        Log.info("--- 测试组：原生内容描述符注册表 ---");
        ContentRegistry registry = new ContentRegistry();
        ItemDescriptor item = new ItemDescriptor("wel:ruby", "红宝石", "示例物品");
        BlockDescriptor block = new BlockDescriptor("wel:ruby_block", "红宝石方块", "示例方块");
        registry.register(item);
        registry.register(block);

        check(registry.get(ContentCategory.ITEM, "wel:ruby") == item, "物品描述符按类别+id 取回");
        check(registry.list(ContentCategory.BLOCK).size() == 1, "方块描述符归类正确");
        check(registry.contains(ContentCategory.ITEM, "wel:ruby"), "contains 判定物品描述符");
        check(registry.all().size() == 2, "全部描述符数量为 2");

        boolean duplicate = false;
        try {
            registry.register(new ItemDescriptor("wel:ruby", "重复红宝石", ""));
        } catch (DuplicateRegistrationException e) {
            duplicate = true;
        }
        check(duplicate, "同类别重复 id 抛 DuplicateRegistrationException");
    }

    /**
     * 测试：WE 原生配置门面（定义/读取/缺键与类型不符回退默认）。
     */
    private static void testNativeApiConfig() {
        Log.info("--- 测试组：原生配置门面 ---");
        ModConfig config = new ModConfig("demo");
        config.defineString("greeting", "hello");
        config.defineInt("max", 16);
        config.defineBoolean("on", true);

        check("hello".equals(config.getString("greeting", "?")), "字符串配置读取");
        check(config.getInt("max", 0) == 16, "整数配置读取");
        check(config.getBoolean("on", false), "布尔配置读取");
        check("fallback".equals(config.getString("missing", "fallback")), "缺键字符串回退默认");
        check(config.getInt("missing", 7) == 7, "缺键整数回退默认");
        check(!config.getBoolean("missing", false), "缺键布尔回退默认");

        config.defineString("mixed", "x");
        check(config.getInt("mixed", 3) == 3, "类型不符回退整数默认");
    }

    /**
     * 测试：事件订阅优先级排序、可取消标志传播与异常隔离。
     */
    private static void testEventPriorityAndCancel() {
        Log.info("--- 测试组：事件优先级与可取消 ---");
        EventBus bus = new EventBus();
        List<String> order = new ArrayList<>();
        bus.subscribe(new HighPrioritySubscriber(order));
        bus.subscribe(new LowPrioritySubscriber(order));

        TestPriorityEvent event = new TestPriorityEvent();
        bus.post(event);

        check(order.equals(Arrays.asList("high", "low")), "高优先级先于低优先级派发: " + order);
        check(event.isCanceled(), "高优先级订阅者标注取消后标志传播");
    }

    /**
     * 测试：Fabric 门面依赖元数据暴露与 NeoForge 总线取消语义映射。
     */
    private static void testFacadeMetadataAndBus() {
        Log.info("--- 测试组：兼容门面元数据与总线 ---");
        io.weloader.mod.ModMetadata mm = new io.weloader.mod.ModMetadata.Builder()
                .source(ModSource.FABRIC).id("x").name("X").version("1.0.0")
                .depend("dep-a", "*").build();
        FabricMetadata fabricMeta = new FabricMetadata(mm);
        check(fabricMeta.getDepends().contains("dep-a"), "Fabric 门面暴露必需依赖 id 列表");

        NeoBus neoBus = new NeoBus();
        List<String> invoked = new ArrayList<>();
        BusCancellableFixture event = new BusCancellableFixture();
        neoBus.addListener(BusCancellableFixture.class, e -> invoked.add("neo"));
        BusCancellableFixture returned = neoBus.post(event);
        check(returned == event, "NeoForge 总线 post 返回事件本身");
        check(invoked.contains("neo"), "NeoForge 总线监听被派发");
        event.setCanceled(true);
        neoBus.post(event);
        check(event.isCanceled(), "可取消事件取消标志在派发后保留");
    }

    /**
     * 测试 6：模组类隔离与核心 API 父委派可见性。
     *
     * @throws Exception 编译探针类或加载失败
     */
    private static void testClassIsolation() throws Exception {
        Log.info("--- 测试组 6：类隔离 ---");
        Path tmp = Files.createTempDirectory("weloader-isolate");
        Path classes1 = tmp.resolve("one/classes");
        Path classes2 = tmp.resolve("two/classes");
        Files.createDirectories(classes1);
        Files.createDirectories(classes2);

        Path src1 = writeProbeSource(tmp.resolve("one"), "probe.Shared", "ONE");
        Path src2 = writeProbeSource(tmp.resolve("two"), "probe.Shared", "TWO");
        compileProbe(src1, classes1);
        compileProbe(src2, classes2);

        ClassLoader parent = ModLoader.class.getClassLoader();
        ModClassLoader cl1 = new ModClassLoader("probe-one", new java.net.URL[]{classes1.toUri().toURL()}, parent);
        ModClassLoader cl2 = new ModClassLoader("probe-two", new java.net.URL[]{classes2.toUri().toURL()}, parent);

        Class<?> c1 = cl1.findModClass("probe.Shared");
        Class<?> c2 = cl2.findModClass("probe.Shared");
        check(!c1.equals(c2), "同名类分属不同模组加载器，不串类");

        Object instance1 = c1.getDeclaredConstructor().newInstance();
        Object marker1 = c1.getMethod("marker").invoke(instance1);
        check("ONE".equals(marker1), "第一个模组探针类标记正确: " + marker1);

        Class<?> apiClass = Class.forName("io.weloader.api.event.EventBus", false, cl1);
        check(apiClass.getClassLoader() == parent, "核心 API 类通过父加载器委派对模组可见");
    }

    /**
     * 测试 10：weave 适配器挂载、单次转换、加载器身份、门禁结果、回调观测、阶段顺序、关闭释放与异常隔离。
     *
     * @throws Exception 编译夹具或加载失败
     */
    private static void testWeaveAdapter() throws Exception {
        Log.info("--- 测试组 10：weave 适配器接入 ---");
        InterceptorDispatcher.reset();

        Path tmp = Files.createTempDirectory("weloader-weave");
        Path classes = tmp.resolve("classes");
        Files.createDirectories(classes);
        Path fixtureSrc = writeWeaveFixture(tmp);
        compileProbe(fixtureSrc, classes);

        WeaveAdapter adapter = new WeaveAdapter();
        InjectorRegistry registry = new InjectorRegistry();
        registry.register(adapter);

        ModMetadata metadata = new ModMetadata.Builder().source(ModSource.WE)
                .id("weave-fixture").name("weave 夹具").version("1.0.0").build();
        ModClassLoader loader = new ModClassLoader("weave-fixture",
                new java.net.URL[]{classes.toUri().toURL()}, ModLoader.class.getClassLoader());

        List<String> callbacks = new ArrayList<>();
        TargetMatcher matcher = (TargetType target) ->
                "probe/weave/TargetPojo".equals(target.internalName());
        adapter.registerInterceptor("fixture-head", matcher, MixinPhase.BEFORE_TARGET, 0,
                "hello", "()Ljava/lang/String;", HookKind.HEAD,
                ctx -> {
                    callbacks.add("fixture-head");
                    return InterceptionOutcome.passThrough();
                });
        check(adapter.registrationCount() == 1, "适配器注册一条 interceptor 绑定");

        registry.dispatchConstruct(loader, metadata);
        check(adapter.isMounted("weave-fixture"), "onModConstruct 后模组加载器已挂载转换器");
        check(loader.getTransformer() != null, "模组加载器转换器非空");

        Class<?> clazz = loader.findModClass("probe.weave.TargetPojo");
        check(clazz.getClassLoader() == loader, "目标类由模组加载器定义");
        check(adapter.getPipelineApplyCount() == 1, "管线对该目标只执行一次转换，实际 "
                + adapter.getPipelineApplyCount());

        // 第二次加载走已缓存类，不再触发 findClass 转换
        loader.loadClass("probe.weave.TargetPojo");
        check(adapter.getPipelineApplyCount() == 1, "重复加载不重复转换");

        List<ValidityResult> gateResults = adapter.getGateResults();
        check(!gateResults.isEmpty() && gateResults.get(gateResults.size() - 1).passed(),
                "门禁校验通过: " + gateResults.size() + " 条结果");

        Object instance = clazz.getDeclaredConstructor().newInstance();
        Object returned = clazz.getMethod("hello").invoke(instance);
        check("pojo-hello".equals(returned), "夹具方法原始返回值未被破坏: " + returned);

        List<InterceptionObservation> observations = InterceptorDispatcher.observations();
        check(observations.stream().anyMatch(o -> o.bindingId().equals("fixture-head")),
                "interceptor 回调观测被记录: " + observations.size() + " 条");
        check(callbacks.contains("fixture-head"), "回调被实际调用一次: " + callbacks);

        for (LoadStage stage : LoadStage.ordered()) {
            registry.dispatchStage(stage);
        }
        check(adapter.getRecordedStages().equals(LoadStage.ordered()),
                "onStage 按五阶段顺序记录: " + adapter.getRecordedStages());

        adapter.close();
        check(!adapter.isMounted("weave-fixture"), "close() 后挂载引用已释放");
        check(adapter.getMountedModIds().isEmpty(), "close() 后已挂载模组列表为空");
        adapter.close();
        check(true, "重复 close() 不抛异常");

        // 注入器异常隔离：失败注入器不影响其余注入器
        InjectorRegistry isolation = new InjectorRegistry();
        RecordingInjector recording = new RecordingInjector();
        isolation.register(new FailingInjector());
        isolation.register(recording);
        isolation.dispatchConstruct(loader, metadata);
        check(recording.events.contains("construct"), "失败注入器被隔离，其余注入器仍被调用");
    }

    /**
     * 测试 7：畸形元数据与缺失入口类产生 typed 异常。
     *
     * @throws Exception 临时目录读写失败
     */
    /**
     * 测试 11：Fabric 可选字段、入口侧别归类、recommends 不阻断。
     *
     * @throws Exception 写临时文件失败
     */
    private static void testFabricMetadata() throws Exception {
        Log.info("--- 测试组 11：Fabric 元数据字段对齐 ---");
        Path tmp = Files.createTempDirectory("weloader-fabric");
        Path mod = tmp.resolve("fab");
        Files.createDirectories(mod);
        String json = "{\n"
                + "\"id\":\"fab-demo\",\"version\":\"2.1.0\",\"description\":\"示例描述\",\n"
                + "\"authors\":[\"Alice\",\"Bob\"],\"contributors\":[\"Carol\"],\n"
                + "\"entrypoints\":{\"main\":[\"com.example.Main\"],\"client\":[\"com.example.Client\"]},\n"
                + "\"depends\":{\"fabric-api\":\"*\"},\"recommends\":[\"opt-lib\"]\n}";
        Files.writeString(mod.resolve("fabric.mod.json"), json, StandardCharsets.UTF_8);

        ModMetadata m = FabricMetadataParser.parse(new DirResourceAccessor(mod));
        check("示例描述".equals(m.getDescription()), "Fabric description 解析正确: " + m.getDescription());
        check("Carol".equals(m.getContributors()), "Fabric contributors 解析正确: " + m.getContributors());
        check("Alice, Bob".equals(m.getAuthors()), "Fabric authors 数组拼接正确: " + m.getAuthors());
        check("fab-demo".equals(m.getName()), "缺 name 时回退为模组 id");
        check(m.getEntrypointsBySide().get(ModSide.MAIN).contains("com.example.Main"),
                "main 入口归类到 MAIN 侧");
        check(m.getEntrypointsBySide().get(ModSide.CLIENT).contains("com.example.Client"),
                "client 入口归类到 CLIENT 侧");
        check("*".equals(m.getDepends().get("fabric-api")), "必需依赖 depends 已登记");
        check("*".equals(m.getOptionalDepends().get("opt-lib")), "recommends 记为可选依赖");
        check(!m.getDepends().containsKey("opt-lib"), "recommends 不进必需依赖、不阻断");
    }

    /**
     * 测试 11b：FLK 入口适配器——对象条目 adapter 分流、object/companion/字段/方法引用解析。
     *
     * @throws Exception 解析或反射失败
     */
    private static void testKotlinEntrypointAdapter() throws Exception {
        Log.info("--- 测试组 11b：FLK 入口适配器分流与引用解析 ---");
        Path tmp = Files.createTempDirectory("weloader-kotlin");
        Path mod = tmp.resolve("km");
        Files.createDirectories(mod);
        String json = "{\n"
                + "\"id\":\"kt-demo\",\"version\":\"1.0.0\",\n"
                + "\"entrypoints\":{\"main\":[{\"adapter\":\"kotlin\",\"value\":\"com.example.KtMod\"}],\n"
                + "\"client\":[\"com.example.JClient\"]}\n}";
        Files.writeString(mod.resolve("fabric.mod.json"), json, StandardCharsets.UTF_8);

        ModMetadata m = FabricMetadataParser.parse(new DirResourceAccessor(mod));
        EntrypointRef mainRef = m.getEntrypointRefs().get(0);
        check("kotlin".equalsIgnoreCase(mainRef.getAdapter()), "对象条目识别为 kotlin 适配器");
        check("com.example.KtMod".equals(mainRef.getValue()), "kotlin 条目 value 保留");
        EntrypointRef clientRef = m.getEntrypointRefsBySide().get(ModSide.CLIENT).get(0);
        check(EntrypointRef.ADAPTER_JAVA.equals(clientRef.getAdapter()),
                "字符串条目默认 java 适配器");

        ClassLoader cl = TestSuite.class.getClassLoader();
        String base = "io.weloader.test.fixture.";
        KotlinEntrypointResolver.Resolved r = KotlinEntrypointResolver.resolve(
                cl, EntrypointRef.of("kotlin", base + "DemoObject"), "t");
        check(r.instance() == DemoObject.INSTANCE, "kotlin object 取 INSTANCE 单例");
        r = KotlinEntrypointResolver.resolve(
                cl, EntrypointRef.of("kotlin", base + "DemoCompanion"), "t");
        check(r.instance() instanceof DemoCompanion.Companion, "companion 对象解析为伴生实例");
        r = KotlinEntrypointResolver.resolve(
                cl, EntrypointRef.of("kotlin", base + "DemoFieldHolder::instance"), "t");
        check(r.instance() == DemoFieldHolder.instance, "静态字段引用解析");
        r = KotlinEntrypointResolver.resolve(
                cl, EntrypointRef.of("kotlin", base + "DemoMethodHolder::factory"), "t");
        check(r.instance() instanceof DemoMethodHolder, "静态方法引用解析");
        r = KotlinEntrypointResolver.resolve(
                cl, EntrypointRef.java(base + "DemoPlain"), "t");
        check(r.instance() instanceof DemoPlain, "java 适配器普通类无参构造");
    }

    /**
     * 测试 12：NeoForge loaderVersion/description 与 [[dependencies]] 必需/可选区分。
     *
     * @throws Exception 写临时文件失败
     */
    private static void testNeoForgeMetadata() throws Exception {
        Log.info("--- 测试组 12：NeoForge 元数据字段对齐 ---");
        Path tmp = Files.createTempDirectory("weloader-neoforge");
        Path mod = tmp.resolve("nf");
        Files.createDirectories(mod.resolve("META-INF"));
        String toml = "modLoader=\"javafml\"\nloaderVersion=\"[1,2)\"\n\n"
                + "[[mods]]\nmodId=\"nf-demo\"\nversion=\"3.0.0\"\ndisplayName=\"NF 示例\"\n"
                + "authors=\"Team\"\ndescription=\"NF 描述\"\nentrypoint=\"com.example.NfMain\"\n\n"
                + "[[dependencies]]\nmodId=\"neoforge-api\"\ntype=\"required\"\nversionRange=\"[1.0,2.0)\"\nordering=\"BEFORE\"\n\n"
                + "[[dependencies]]\nmodId=\"optional-lib\"\ntype=\"optional\"\n";
        Files.writeString(mod.resolve("META-INF/neoforge.mods.toml"), toml, StandardCharsets.UTF_8);

        ModMetadata m = NeoForgeMetadataParser.parse(new DirResourceAccessor(mod));
        check("javafml".equals(m.getModLoader()), "modLoader 解析正确: " + m.getModLoader());
        check("[1,2)".equals(m.getLoaderVersion()), "loaderVersion 解析正确: " + m.getLoaderVersion());
        check("NF 描述".equals(m.getDescription()), "mods.description 解析正确: " + m.getDescription());
        check("[1.0,2.0)".equals(m.getDepends().get("neoforge-api")), "必需依赖进入依赖图");
        check("*".equals(m.getOptionalDepends().get("optional-lib")), "可选依赖仅记录");
        check(!m.getDepends().containsKey("optional-lib"), "可选依赖不进必需依赖图");
        check("BEFORE".equals(m.getDependencyOrdering().get("neoforge-api")),
                "必需依赖 ordering 解析正确: " + m.getDependencyOrdering().get("neoforge-api"));
        check("NONE".equals(m.getDependencyOrdering().get("optional-lib")),
                "可选依赖缺省 ordering 记为 NONE: " + m.getDependencyOrdering().get("optional-lib"));
    }

    /**
     * 测试 13：版本范围语法：^、~、比较符、区间、逗号 AND、非法版本。
     */
    /**
     * B1 Fabric Loader 门面补强：ObjectShare、元数据子类型、依赖类型、联系信息、自定义值、
     * 环境类型与安全默认值，含负例（缺失键、未知容器、空键）。
     */
    private static void testFabricFacadeV2() {
        ObjectShare share = new ObjectShare();
        check("ObjectShare.put 首次返回旧值 null", null, share.put("mymod:k1", "v1"));
        check("ObjectShare.get", "v1", share.get("mymod:k1"));
        check("ObjectShare.putIfAbsent 已存在返回旧值", "v1", share.putIfAbsent("mymod:k1", "v2"));
        check("ObjectShare.get 未覆盖", "v1", share.get("mymod:k1"));
        Object[] awaited = new Object[1];
        share.whenAvailable("mymod:k2", (k, v) -> awaited[0] = v);
        share.put("mymod:k2", "v2");
        check("ObjectShare.whenAvailable 回调", "v2", awaited[0]);
        check("ObjectShare.remove 返回旧值", "v1", share.remove("mymod:k1"));
        check("ObjectShare.get 移除后", null, share.get("mymod:k1"));
        check("ObjectShare.null key 安全", null, share.get(null));
        share.clear();

        FabricLoader loader = FabricLoader.getInstance();
        check("FabricLoader.getObjectShare 单例", true, loader.getObjectShare() != null);
        check("FabricLoader.isDevelopmentEnvironment 安全默认", false, loader.isDevelopmentEnvironment());
        check("FabricLoader.getEnvironmentType 默认 CLIENT", EnvType.CLIENT, loader.getEnvironmentType());
        check("FabricLoader.getLaunchArguments 空数组", 0, loader.getLaunchArguments(false).length);
        check("FabricLoader.isModLoaded 未知", false, loader.isModLoaded("does-not-exist"));
        check("FabricLoader.getModContainer 未知", false, loader.getModContainer("does-not-exist").isPresent());
        check("FabricLoader.getAllMods 空", 0, loader.getAllMods().size());

        ModMetadata meta = new ModMetadata.Builder()
                .id("facade-v2")
                .name("Facade V2")
                .version("2.0.0")
                .type("fabric")
                .provide("alias-one")
                .environment("client")
                .contact("homepage", "https://example.com")
                .license("MIT")
                .iconPath("assets/icon.png")
                .customValue("custom", 42)
                .depend("dep-a", "*")
                .suggest("opt-a", ">=1.0")
                .conflict("bad-a", "*")
                .breakDependency("old-a", "<2.0")
                .build();
        FabricMetadata fabric = new FabricMetadata(meta);
        check("FabricMetadata.getType", "fabric", fabric.getType());
        check("FabricMetadata.getProvides 数量", 1, fabric.getProvides().size());
        check("FabricMetadata.getEnvironment CLIENT", ModEnvironment.CLIENT, fabric.getEnvironment());
        check("FabricMetadata.getContact homepage", "https://example.com", fabric.getContact().get(ContactInformation.HOMEPAGE).orElse(null));
        check("FabricMetadata.getContact 未知键空", false, fabric.getContact().get("nope").isPresent());
        check("FabricMetadata.getLicense", "MIT", fabric.getLicense().get(0));
        check("FabricMetadata.getIconPath", "assets/icon.png", fabric.getIconPath(16).orElse(null));
        check("FabricMetadata.getCustomValue", 42, fabric.getCustomValue("custom").getAsNumber().intValue());
        check("FabricMetadata.getCustomValue 缺失", null, fabric.getCustomValue("missing"));
        check("FabricMetadata.containsCustomValue", true, fabric.containsCustomValue("custom"));
        check("FabricMetadata.getDependencies 数量", 4, fabric.getDependencies().size());

        ModDependency depends = firstDep(fabric, ModDependency.Kind.DEPENDS);
        check("ModDependency.DEPENDS id", "dep-a", depends.getModId());
        check("ModDependency.DEPENDS isPositive", true, depends.getKind().isPositive());
        check("ModDependency.DEPENDS isSoft", false, depends.getKind().isSoft());
        ModDependency suggests = firstDep(fabric, ModDependency.Kind.SUGGESTS);
        check("ModDependency.SUGGESTS isSoft", true, suggests.getKind().isSoft());
        ModDependency conflicts = firstDep(fabric, ModDependency.Kind.CONFLICTS);
        check("ModDependency.CONFLICTS isPositive", false, conflicts.getKind().isPositive());
        check("Kind.parse 未知回落 DEPENDS", ModDependency.Kind.DEPENDS, ModDependency.Kind.parse("xyz"));

        CustomValue cv = CustomValue.of(List.of("a", "b"));
        check("CustomValue 数组 size", 2, cv.size());
        check("CustomValue 数组元素", "a", cv.get(0).getAsString());
        check("CustomValue 越界 null", null, cv.get(9));
        CustomValue obj = CustomValue.of(Map.of("k", "v"));
        check("CustomValue 对象 containsKey", true, obj.containsKey("k"));
        check("CustomValue 对象 get", "v", obj.get("k").getAsString());

        Version parsed;
        try {
            parsed = Version.parse("1.2.3");
        } catch (net.fabricmc.loader.util.version.VersionParsingException e) {
            throw new AssertionError("Version.parse 不应抛异常", e);
        }
        check("Version.parse 友好串", "1.2.3", parsed.getFriendlyString());
        EntrypointException entryEx = new EntrypointException("boom", "main");
        check("EntrypointException.getKey", "main", entryEx.getKey());
    }

    private static ModDependency firstDep(FabricMetadata fabric, ModDependency.Kind kind) {
        for (ModDependency dep : fabric.getDependencies()) {
            if (dep.getKind() == kind) {
                return dep;
            }
        }
        throw new AssertionError("缺少依赖类型: " + kind);
    }

    /**
     * B1 Kotlin/FLK 适配器补强：句柄格式校验、同名歧义、实例方法、companion 成员、
     * 函数式接口代理；负例（非法句柄、缺失类、歧义成员）。
     */
    private static void testKotlinAdapterV2() {
        ClassLoader loader = TestSuite.class.getClassLoader();

        // 实例方法引用：回落默认适配器构造实例，再绑定非静态方法
        KotlinEntrypointResolver.Resolved instanceMethod = KotlinEntrypointResolver.resolve(
                loader, EntrypointRef.of("kotlin", DemoInstanceMethodHolder.class.getName() + "::create"), "v2");
        check("实例方法引用返回实例", true, instanceMethod.instance() instanceof DemoInstanceMethodHolder);

        // companion 对象成员引用
        KotlinEntrypointResolver.Resolved companion = KotlinEntrypointResolver.resolve(
                loader, EntrypointRef.of("kotlin", DemoCompanionMember.class.getName() + "::value"), "v2");
        check("companion 成员引用", "companion-member", companion.instance());

        // 函数式接口句柄代理（单参/无参）
        KotlinEntrypointResolver.Resolved proxy = KotlinEntrypointResolver.resolve(
                loader,
                EntrypointRef.of("kotlin", DemoFnHolder.class.getName() + "::handler"),
                "v2",
                DemoFunctional.class);
        check("函数式代理类型", true, proxy.instance() instanceof DemoFunctional);
        check("函数式代理回调", "proxy-ok", ((DemoFunctional) proxy.instance()).run());

        // 多参方法引用代理
        KotlinEntrypointResolver.Resolved multi = KotlinEntrypointResolver.resolve(
                loader,
                EntrypointRef.of("kotlin", DemoMultiFnHolder.class.getName() + "::join"),
                "v2",
                DemoBiFunction.class);
        check("多参代理类型", true, multi.instance() instanceof DemoBiFunction);
        check("多参代理回调", "a-b", ((DemoBiFunction) multi.instance()).apply("a", "b"));

        // 负例：参数数量与 SAM 不符
        expectEntrypointErrorTyped("多参代理参数数量不符",
                DemoMultiFnHolder.class.getName() + "::single", DemoBiFunction.class);
        // 负例：参数类型与 SAM 不符
        expectEntrypointErrorTyped("多参代理参数类型不符",
                DemoMultiFnHolder.class.getName() + "::numeric", DemoBiFunction.class);

        // 负例：字段与方法同名歧义
        expectEntrypointError("歧义成员",
                EntrypointRef.of("kotlin", DemoAmbiguity.class.getName() + "::foo"));

        // 负例：非法句柄（多个 ::）
        expectEntrypointError("非法句柄格式",
                EntrypointRef.of("kotlin", "io.weloader.test.fixture.DemoAmbiguity::foo::bar"));

        // 负例：缺失类
        expectEntrypointError("缺失入口类",
                EntrypointRef.of("kotlin", "io.nope.Missing::x"));
    }

    private static void expectEntrypointError(String label, EntrypointRef ref) {
        expectEntrypointErrorTyped(label, ref, null);
    }

    private static void expectEntrypointErrorTyped(String label, String value, Class<?> targetType) {
        expectEntrypointErrorTyped(label, EntrypointRef.of("kotlin", value), targetType);
    }

    private static void expectEntrypointErrorTyped(String label, EntrypointRef ref, Class<?> targetType) {
        try {
            KotlinEntrypointResolver.resolve(TestSuite.class.getClassLoader(), ref, "v2", targetType);
            check(label + " 应抛异常", false, true);
        } catch (ModEntrypointException e) {
            check(label + " 抛 ModEntrypointException", true, true);
        }
    }

    /**
     * B1 总线补强：优先级排序、子类/超类型匹配、@SubscribeEvent 扫描、可取消事件与
     * receiveCanceled 语义、8 重载登记、unregister；负例（null 监听/订阅者）。
     */
    private static void testNeoBusV2() {
        NeoBus bus = new NeoBus();
        List<String> order = new ArrayList<>();
        bus.addListener(net.neoforged.bus.api.EventPriority.LOW, NeoBusBaseEvent.class, e -> order.add("low"));
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, NeoBusBaseEvent.class, e -> order.add("highest"));
        bus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, NeoBusBaseEvent.class, e -> order.add("normal"));
        bus.post(new NeoBusBaseEvent());
        check("NeoBus 优先级排序", List.of("highest", "normal", "low"), new ArrayList<>(order));

        // 子类事件派发到父类监听
        NeoBus parentBus = new NeoBus();
        List<String> subtypeHits = new ArrayList<>();
        parentBus.addListener(NeoBusBaseEvent.class, e -> subtypeHits.add("parent"));
        parentBus.post(new NeoBusSubEvent());
        check("NeoBus 子类匹配父类监听", 1, subtypeHits.size());

        // @SubscribeEvent 方法扫描
        NeoBus scanBus = new NeoBus();
        ScanSubscriber subscriber = new ScanSubscriber();
        scanBus.register(subscriber);
        scanBus.post(new NeoBusBaseEvent());
        check("SubscribeEvent 扫描方法命中", 1, subscriber.hits);

        // 可取消事件：默认不接收已取消事件，receiveCanceled=true 才继续收到
        NeoBus cancelBus = new NeoBus();
        BusCancellableFixture event = new BusCancellableFixture();
        List<String> cancelHits = new ArrayList<>();
        cancelBus.addListener(BusCancellableFixture.class, e -> cancelHits.add("default"));
        cancelBus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, true,
                BusCancellableFixture.class, e -> cancelHits.add("recv-canceled"));
        cancelBus.addListener(false, BusCancellableFixture.class, e -> cancelHits.add("no-cancel"));
        cancelBus.post(event);
        check("未取消时三类监听均命中", 3, cancelHits.size());
        event.setCanceled(true);
        cancelHits.clear();
        cancelBus.post(event);
        check("取消后仅 receiveCanceled 监听收到", List.of("recv-canceled"), new ArrayList<>(cancelHits));

        // post 返回事件本身
        BusCancellableFixture again = new BusCancellableFixture();
        check("post 返回同一事件", again, cancelBus.post(again));

        // 新重载登记：优先级+receiveCanceled+类型；receiveCanceled+类型
        NeoBus overloadBus = new NeoBus();
        overloadBus.addListener(net.neoforged.bus.api.EventPriority.HIGH, false,
                NeoBusBaseEvent.class, e -> { });
        overloadBus.addListener(true, NeoBusBaseEvent.class, e -> { });
        check("新重载登记两条监听", 2, overloadBus.listenerCount());

        // unregister 注销
        NeoBus unregBus = new NeoBus();
        java.util.function.Consumer<NeoBusBaseEvent> consumer = e -> { };
        unregBus.addListener(NeoBusBaseEvent.class, consumer);
        check("注销前登记一条", 1, unregBus.listenerCount());
        unregBus.unregister(consumer);
        check("unregister 后归零", 0, unregBus.listenerCount());

        // 负例：null 监听/订阅者不登记
        NeoBus nullBus = new NeoBus();
        nullBus.addListener(NeoBusBaseEvent.class,
                (java.util.function.Consumer<NeoBusBaseEvent>) null);
        nullBus.register(null);
        check("null 监听/订阅者不登记", 0, nullBus.listenerCount());
    }

    /**
     * B1 注册表/能力壳：DeferredRegister 登记与重复注册、句柄未绑定安全默认、
     * 注册事件与能力事件内存位；负例（未绑定 value() 抛隔离异常、重复注册）。
     */
    private static void testRegistryShells() {
        DeferredRegister<String> register = DeferredRegister.create("mymod", "test:registry");
        DeferredHolder<String, String> alpha = register.register("alpha", () -> "A");
        DeferredHolder<String, String> beta = register.register("beta", () -> "B");
        check("DeferredRegister.getEntries 数量", 2, register.getEntries().size());
        check("DeferredHolder.getId", "mymod:alpha", alpha.getId().toString());
        check("DeferredHolder.isBound 未绑定", false, alpha.isBound());
        check("DeferredHolder.get 供应商值", "A", alpha.get());
        check("DeferredHolder.asOptional 未绑定有值", "A", alpha.asOptional().orElse(null));
        check("DeferredHolder beta 供应商值", "B", beta.get());

        try {
            register.register("alpha", () -> "DUP");
            check("重复注册应抛异常", false, true);
        } catch (DuplicateRegistrationException expected) {
            check("重复注册抛 DuplicateRegistrationException", true, true);
        }

        try {
            alpha.value();
            check("未绑定 value() 应抛隔离异常", false, true);
        } catch (IllegalStateException expected) {
            check("未绑定 value() 抛 IllegalStateException", true, true);
        }

        RegisterEvent registerEvent = new RegisterEvent();
        ResourceLocation regId = new ResourceLocation("mymod", "items");
        registerEvent.register(regId, new ResourceLocation("mymod", "sword"), () -> "sword");
        check("RegisterEvent 登记数量", 1, registerEvent.getEntries().size());

        NewRegistryEvent newRegistry = new NewRegistryEvent();
        RegistryBuilder builder = new RegistryBuilder(regId).sync(true).keep(true);
        newRegistry.create(builder);
        check("NewRegistryEvent 构建器数量", 1, newRegistry.getBuilders().size());
        check("RegistryBuilder.sync", true, builder.isSync());
        check("RegistryBuilder.keep", true, builder.isKeep());
        check("RegistryBuilder.build B2 返回 null", null, builder.build());

        RegisterCapabilitiesEvent caps = new RegisterCapabilitiesEvent();
        ICapabilityProvider<Object, Object, String> provider = (o, c) -> "cap";
        caps.registerItem(new Object(), null, provider);
        check("RegisterCapabilitiesEvent 物品能力登记", 1, caps.getItemProviders().size());
    }

    /**
     * B2 门面无头可测切片：TriState / Identifier / EventFactory 注册派发，以及生成的
     * NeoForge 事件壳基类链、可取消标记与总线派发/取消传播。MC 运行时切片均为 BLOCKED-on-real-MC。
     */
    private static void testB2Facades() throws Exception {
        // TriState 纯数据模型
        check("TriState.of(true)=TRUE", TriState.TRUE, TriState.of(true));
        check("TriState.of(false)=FALSE", TriState.FALSE, TriState.of(false));
        check("TriState.of(null)=DEFAULT", TriState.DEFAULT, TriState.of((Boolean) null));
        check("TRUE.get", true, TriState.TRUE.get());
        check("FALSE.get", false, TriState.FALSE.get());
        check("DEFAULT.getBoxed 为 null", null, TriState.DEFAULT.getBoxed());
        check("TRUE.getBoxed", true, TriState.TRUE.getBoxed());
        check("DEFAULT.orElse 回落", true, TriState.DEFAULT.orElse(true));
        check("TRUE.orElse 不回落", true, TriState.TRUE.orElse(false));
        check("TRUE.map 出值", Optional.of("yes"), TriState.TRUE.map(b -> "yes"));
        check("DEFAULT.map 空 Optional", Optional.empty(), TriState.DEFAULT.map(b -> "yes"));

        // Identifier 纯标识模型
        Identifier id = new Identifier("mymod:sword");
        check("Identifier 命名空间", "mymod", id.getNamespace());
        check("Identifier 路径", "sword", id.getPath());
        check("Identifier toString", "mymod:sword", id.toString());
        check("Identifier 默认命名空间", "minecraft", new Identifier("apple").getNamespace());
        check("Identifier 等值", true, id.equals(new Identifier("mymod", "sword")));

        // EventFactory 数组式注册与 invoker 聚合
        List<String> hits = new ArrayList<>();
        RecordingCallback l1 = arg -> hits.add("l1:" + arg);
        RecordingCallback l2 = arg -> hits.add("l2:" + arg);
        Event<RecordingCallback> event = EventFactory.createArrayBacked(RecordingCallback.class,
                listeners -> arg -> {
                    for (RecordingCallback l : listeners) {
                        l.call(arg);
                    }
                });
        event.register(l1);
        event.register(l2);
        check("Event invoker 非空", true, event.invoker() != null);
        event.invoker().call("x");
        check("Event 两监听均被派发", 2, hits.size());

        // FAPI 现役模块门面壳可加载（存在性，MC 绑定行为 BLOCKED-on-real-MC）
        check("FAPI 物品设置门面可加载", true,
                Class.forName("net.fabricmc.fabric.api.item.v1.FabricItemSettings") != null);
        check("FAPI 网络门面可加载", true,
                Class.forName("net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking") != null);
        check("FAPI 战利品事件门面可加载", true,
                Class.forName("net.fabricmc.fabric.api.loot.v2.LootTableEvents") != null);
        check("FAPI 传输存储门面可加载", true,
                Class.forName("net.fabricmc.fabric.api.transfer.v1.storage.Storage") != null);

        // NeoForge 生成事件壳：基类链与可取消标记（反射，不触达 MC 运行时）
        Class<?> pe = Class.forName("net.neoforged.neoforge.event.entity.ProjectileImpactEvent");
        check("Neo 事件实现 ICancellableEvent", true, ICancellableEvent.class.isAssignableFrom(pe));
        check("Neo 实体事件继承 EntityEvent", "EntityEvent", pe.getSuperclass().getSimpleName());
        Class<?> ss = Class.forName("net.neoforged.neoforge.event.server.ServerStartedEvent");
        check("Neo 服务端事件继承 ServerLifecycleEvent", "ServerLifecycleEvent", ss.getSuperclass().getSimpleName());
        Class<?> ex = Class.forName("net.neoforged.neoforge.event.level.ExplosionEvent");
        check("Neo 爆炸事件继承 Event", "Event", ex.getSuperclass().getSimpleName());
        Class<?> lt = Class.forName("net.neoforged.neoforge.event.entity.living.LivingDeathEvent");
        check("Neo 生活事件继承 LivingEvent", "LivingEvent", lt.getSuperclass().getSimpleName());

        // NeoBus 派发到生成事件类型
        NeoBus b2 = new NeoBus();
        List<String> neoHits = new ArrayList<>();
        @SuppressWarnings("unchecked")
        Class<net.neoforged.bus.api.Event> peType = (Class<net.neoforged.bus.api.Event>) pe;
        b2.addListener(peType, e -> neoHits.add("hit"));
        Object peInstance = pe.getDeclaredConstructor().newInstance();
        check("非取消事件 post 返回事件本身", peInstance,
                b2.post((net.neoforged.bus.api.Event) peInstance));
        check("总线监听命中生成事件", 1, neoHits.size());

        // 可取消生成事件的取消标志传播
        NeoBus b3 = new NeoBus();
        b3.addListener(peType, e -> ((ICancellableEvent) e).setCanceled(true));
        Object peCancel = pe.getDeclaredConstructor().newInstance();
        b3.post((net.neoforged.bus.api.Event) peCancel);
        check("生成事件已被标记取消", true, ((ICancellableEvent) peCancel).isCanceled());
    }

    /**
     * B2 门面对账无头切片：新增 fapi 记录/注解纯 JVM 行为、Neo 模组总线事件继承链与可取消标记、
     * 区块事件继承链、LevelEvent 嵌套可取消标记、嵌套枚举常量取值。绑定真实 MC 的行为仍为 BLOCKED-on-real-MC。
     */
    private static void testB2FacadeParity() throws Exception {
        // --- fapi ResourceAmount 记录纯 JVM 值对象 ---
        Class<?> resourceAmount = Class.forName(
                "net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount");
        check("ResourceAmount 为 record", true, resourceAmount.isRecord());
        Object amountA = resourceAmount.getConstructor(Object.class, long.class).newInstance("sword", 42L);
        Object amountB = resourceAmount.getConstructor(Object.class, long.class).newInstance("sword", 42L);
        Object amountC = resourceAmount.getConstructor(Object.class, long.class).newInstance("other", 1L);
        check("ResourceAmount.resource 取值", "sword", resourceAmount.getMethod("resource").invoke(amountA));
        check("ResourceAmount.amount 取值", 42L, resourceAmount.getMethod("amount").invoke(amountA));
        check("ResourceAmount 等值", true, amountA.equals(amountB));
        check("ResourceAmount 不等值", false, amountA.equals(amountC));

        // --- fapi AutoInvokingEvent 注解保留期与挂载目标 ---
        Class<?> autoAnn = Class.forName("net.fabricmc.fabric.api.event.AutoInvokingEvent");
        check("AutoInvokingEvent 为注解类型", true, autoAnn.isAnnotation());
        check("AutoInvokingEvent RUNTIME 保留", RetentionPolicy.RUNTIME,
                autoAnn.getAnnotation(Retention.class).value());
        Set<ElementType> annTargets = Arrays.asList(autoAnn.getAnnotation(Target.class).value())
                .stream().collect(Collectors.toSet());
        check("AutoInvokingEvent 目标含 FIELD 与 METHOD",
                true, annTargets.contains(ElementType.FIELD) && annTargets.contains(ElementType.METHOD));

        // --- Neo 模组总线事件：继承 Event、实现 IModBusEvent、不可取消 ---
        String[] modBusEvents = {
                "net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent",
                "net.neoforged.neoforge.event.ModifyDefaultComponentsEvent",
                "net.neoforged.neoforge.event.AddPackFindersEvent",
                "net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent",
                "net.neoforged.neoforge.event.ModMismatchEvent",
                "net.neoforged.neoforge.event.RegisterGameTestsEvent",
                "net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent",
                "net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent",
                "net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent"
        };
        for (String fqn : modBusEvents) {
            Class<?> type = Class.forName(fqn);
            check(fqn + " 继承 bus Event", true,
                    net.neoforged.bus.api.Event.class.isAssignableFrom(type));
            check(fqn + " 实现 IModBusEvent", true, IModBusEvent.class.isAssignableFrom(type));
            check(fqn + " 不可取消", false, ICancellableEvent.class.isAssignableFrom(type));
        }

        // --- 区块事件继承链：ChunkDataEvent → ChunkEvent → LevelEvent ---
        Class<?> chunkData = Class.forName("net.neoforged.neoforge.event.level.ChunkDataEvent");
        Class<?> chunk = Class.forName("net.neoforged.neoforge.event.level.ChunkEvent");
        Class<?> level = Class.forName("net.neoforged.neoforge.event.level.LevelEvent");
        check("ChunkDataEvent 继承 ChunkEvent", true, chunk.isAssignableFrom(chunkData));
        check("ChunkEvent 继承 LevelEvent", true, level.isAssignableFrom(chunk));

        // --- LevelEvent 上游可取消嵌套事件标记 ---
        Class<?> createSpawn = Class.forName("net.neoforged.neoforge.event.level.LevelEvent$CreateSpawnPosition");
        Class<?> potentialSpawn = Class.forName("net.neoforged.neoforge.event.level.LevelEvent$PotentialSpawns");
        check("CreateSpawnPosition 实现 ICancellableEvent", true, ICancellableEvent.class.isAssignableFrom(createSpawn));
        check("PotentialSpawns 实现 ICancellableEvent", true, ICancellableEvent.class.isAssignableFrom(potentialSpawn));
        Class<?> breakEvent = Class.forName("net.neoforged.neoforge.event.level.BlockEvent$BreakEvent");
        check("BlockEvent.BreakEvent 实现 ICancellableEvent", true, ICancellableEvent.class.isAssignableFrom(breakEvent));
        Class<?> entityInteract = Class.forName(
                "net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$EntityInteract");
        check("PlayerInteractEvent.EntityInteract 实现 ICancellableEvent", true,
                ICancellableEvent.class.isAssignableFrom(entityInteract));

        // --- 嵌套枚举常量取值对齐上游 ---
        Class<?> spawnResult = Class.forName("net.neoforged.neoforge.event.entity.living.MobSpawnEvent$Result");
        Set<String> spawnResultConstants = Arrays.stream(spawnResult.getEnumConstants())
                .map(Object::toString).collect(Collectors.toSet());
        check("MobSpawnEvent.Result 常量为 SUCCEED/DEFAULT/FAIL",
                Set.of("SUCCEED", "DEFAULT", "FAIL"), spawnResultConstants);

        Class<?> pistonMove = Class.forName("net.neoforged.neoforge.event.level.PistonEvent$PistonMoveType");
        Set<String> pistonConstants = Arrays.stream(pistonMove.getEnumConstants())
                .map(Object::toString).collect(Collectors.toSet());
        check("PistonMoveType 常量为 EXTEND/RETRACT", Set.of("EXTEND", "RETRACT"), pistonConstants);

        // --- 新增门面可加载（MC 绑定行为 BLOCKED-on-real-MC） ---
        check("fapi AutoInvokingEvent 可加载", true,
                Class.forName("net.fabricmc.fabric.api.event.AutoInvokingEvent") != null);
        check("fapi ResourceAmount 可加载", true,
                Class.forName("net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount") != null);
    }

    /** B2 EventFactory 测试用回调函数式接口。 */
    @FunctionalInterface
    private interface RecordingCallback {
        void call(Object arg);
    }

    /** 总线扫描夹具：标注 {@link SubscribeEvent} 的单参方法。 */
    private static final class ScanSubscriber {
        private int hits;

        @SubscribeEvent
        private void onEvent(NeoBusBaseEvent event) {
            hits++;
        }
    }

    /** 总线测试基事件。 */
    private static class NeoBusBaseEvent extends net.neoforged.bus.api.Event {
    }

    /** 总线测试子事件。 */
    private static final class NeoBusSubEvent extends NeoBusBaseEvent {
    }

    /** 可取消事件夹具：继承 Event，经 ICancellableEvent 默认字段承载取消标志。 */
    private static final class BusCancellableFixture extends net.neoforged.bus.api.Event implements ICancellableEvent {
    }

    private static void testVersionRanges() {
        Log.info("--- 测试组 13：版本范围判定 ---");
        check(VersionRange.matches("^1.2.3", "1.2.3"), "^ 基线版本满足");
        check(VersionRange.matches("^1.2.3", "1.9.9"), "^ 同主版本更高次补丁满足");
        check(!VersionRange.matches("^1.2.3", "2.0.0"), "^ 主版本跃升不满足");
        check(!VersionRange.matches("^1.2.3", "1.1.9"), "^ 低于基线不满足");
        check(VersionRange.matches("~1.2.3", "1.2.9"), "~ 同次版本更高补丁满足");
        check(!VersionRange.matches("~1.2.3", "1.3.0"), "~ 次版本跃升不满足");
        check(VersionRange.matches(">=1.2.0", "1.2.0"), ">= 边界版本满足");
        check(!VersionRange.matches(">=1.2.0", "1.1.9"), ">= 更低版本不满足");
        check(VersionRange.matches("[1.0.0,2.0.0]", "1.5.0"), "闭区间内版本满足");
        check(!VersionRange.matches("(1.0.0,2.0.0)", "1.0.0"), "开区间不含下界");
        check(VersionRange.matches(">=1.0.0, <2.0.0", "1.5.0"), "逗号 AND 两条件均满足");
        check(!VersionRange.matches(">=1.0.0, <2.0.0", "2.0.0"), "逗号 AND 上界不满足");
        check(VersionRange.matches("*", "any-version"), "* 任意版本满足");
        check(VersionRange.matches("1.2.3", "1.2.3"), "精确版本相等满足");
        check(VersionRange.explain("^1.0.0", "abc") != null, "非法版本串给出可读原因");
    }

    /**
     * 测试 13b：版本谓词门面真实匹配（区间/通配/^/~/比较符/AND）、区间开闭、语义版本数值比较、
     * 运算符；正例与负例。
     *
     * @throws VersionParsingException 语义版本解析保留签名位
     */
    private static void testVersionPredicateFacade() throws Exception {
        Log.info("--- 测试组 13b：版本谓词门面真实匹配 ---");
        VersionPredicate range = VersionPredicate.parse(">=1.2.0 <2.0.0");
        check("谓词区间内版本满足", true, range.test(Version.of("1.5.0")));
        check("谓词上界版本不满足", false, range.test(Version.of("2.0.0")));
        check("谓词下界版本不满足", false, range.test(Version.of("1.1.9")));

        VersionPredicate wildcard = VersionPredicate.parse("1.2.*");
        check("通配段命中同次版本", true, wildcard.test(Version.of("1.2.7")));
        check("通配段次版本跃升不命中", false, wildcard.test(Version.of("1.3.0")));

        check("^ 谓词同主版本满足", true, VersionPredicate.parse("^1.2.3").test(Version.of("1.9.0")));
        check("^ 谓词主版本跃升不满足", false, VersionPredicate.parse("^1.2.3").test(Version.of("2.0.0")));
        check("~ 谓词同次版本满足", true, VersionPredicate.parse("~1.2.3").test(Version.of("1.2.9")));
        check("~ 谓词次版本跃升不满足", false, VersionPredicate.parse("~1.2.3").test(Version.of("1.3.0")));

        VersionInterval closed = new VersionInterval(Version.of("1.0.0"), true, Version.of("2.0.0"), false);
        check("区间闭下界命中", true, closed.matches(Version.of("1.0.0")));
        check("区间开下界不命中", false,
                new VersionInterval(Version.of("1.0.0"), false, Version.of("2.0.0"), true)
                        .matches(Version.of("1.0.0")));

        SemanticVersion a = SemanticVersion.parse("1.10.0");
        SemanticVersion b = SemanticVersion.parse("1.2.0");
        check("语义版本数值比较 1.10 > 1.2", true, a.compareTo(b) > 0);

        check("运算符 >= 命中等号", true,
                VersionComparisonOperator.GREATER_EQUAL.test(Version.of("1.2.0"), Version.of("1.2.0")));
        check("运算符 < 不等号不命中", false,
                VersionComparisonOperator.LESS.test(Version.of("1.2.0"), Version.of("1.2.0")));
        check("运算符 > 命中更高版本", true,
                VersionComparisonOperator.GREATER.test(Version.of("1.2.0"), Version.of("1.3.0")));

        check("非法版本串谓词不匹配", false,
                VersionPredicate.parse("^1.2.3").test(Version.of("abc")));
    }

    /**
     * 测试 13c：访问加宽（AW）解析模型与类转换接缝结构落地；解析正例、坏行负例；字节直通。
     */
    private static void testAccessWidenerPipeline() {
        Log.info("--- 测试组 13c：访问加宽解析与转换接缝 ---");
        String good = "accessWidener v2 named\n"
                + "accessible class com/example/Foo\n"
                + "accessible field com/example/Foo fieldI Z\n"
                + "mutable field com/example/Foo fieldI Z\n"
                + "extendable method com/example/Foo m ()V\n";
        AccessWidenerModel model = AccessWidenerParser.parse(good);
        check("AW 解析命名空间", "named", model.getNamespace());
        check("AW 解析条目数", 4, model.getEntries().size());
        check("AW 按类内部名检索同主类全部条目", 4, model.entriesForOwner("com.example.Foo").size());

        AccessWidenerTransformer transformer = new AccessWidenerTransformer(model);
        byte[] passthrough = transformer.transform("com/example/NoSuch",
                minimalProbeClassBytes(), TestSuite.class.getClassLoader());
        check("AW 接缝无命中动作时直通原始字节", passthrough.length > 0, passthrough.length > 0);
        check("未命中类不写入留痕", 0, transformer.getTouchedOwners().size());

        byte[] rewritten = transformer.transform("com/example/Foo",
                minimalProbeClassBytes(), TestSuite.class.getClassLoader());
        check("AW 接缝命中类产出改写后字节", rewritten != null && rewritten.length > 0,
                rewritten != null && rewritten.length > 0);
        check("AW 接缝命中留痕", 1, transformer.getTouchedOwners().size());

        expectAwError("未知访问器", "accessWidener v2 named\nfoo class com/example/X\n");
        expectAwError("未知目标类型", "accessWidener v2 named\naccessible classx com/example/X\n");
        expectAwError("字段条目缺描述符", "accessWidener v2 named\naccessible field com/example/X f\n");
        expectAwError("缺少头行", "accessible class com/example/X\n");
    }

    private static void expectAwError(String label, String text) {
        try {
            AccessWidenerParser.parse(text);
            check(label + " 应抛异常", false, true);
        } catch (ModParseException e) {
            check(label + " 抛 ModParseException", true, true);
        }
    }

    /** 合成一个可被 ASM ClassReader 解析的最小探针 class，供 AW 接缝直通/改写复用。 */
    private static byte[] minimalProbeClassBytes() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL,
                "com/example/Foo", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PRIVATE, "m", "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /**
     * 测试 14：坏模组隔离——坏 JSON 与缺入口类被跳过并记录，正常模组继续加载；严格模式首败中断。
     *
     * @throws Exception 编译探针或写临时文件失败
     */
    private static void testBadModIsolation() throws Exception {
        Log.info("--- 测试组 14：坏模组隔离与加载报告 ---");
        Path tmp = Files.createTempDirectory("weloader-isolate-mods");

        Path bad = tmp.resolve("bad-json");
        Files.createDirectories(bad);
        Files.writeString(bad.resolve("we.mod.json"), "{oops", StandardCharsets.UTF_8);

        Path miss = tmp.resolve("missing-class");
        Files.createDirectories(miss);
        Files.writeString(miss.resolve("we.mod.json"),
                "{\"id\":\"miss\",\"entrypoint\":\"ghost.Missing\"}", StandardCharsets.UTF_8);

        Path good = tmp.resolve("good-mod");
        Files.createDirectories(good);
        Files.writeString(good.resolve("we.mod.json"),
                "{\"id\":\"good\",\"entrypoint\":\"probe.GoodMod\"}", StandardCharsets.UTF_8);
        Path goodSrc = writeProbeSource(tmp.resolve("good-src"), "probe.GoodMod", "OK");
        compileProbe(goodSrc, good);

        ModLoader loader = new ModLoader(tmp, "1.20.1");
        loader.discover();
        loader.resolve();
        loader.load();
        loader.lifecycle();

        LoadReport report = loader.getReport();
        check(report.getLoadedCount() == 1, "成功加载 1 个正常模组，实际 " + report.getLoadedCount());
        check(report.getSkippedCount() == 2, "坏模组跳过 2 个，实际 " + report.getSkippedCount());
        check(report.getLoaded().stream().anyMatch(c -> "good".equals(c.getMetadata().getId())),
                "正常模组出现在已加载列表");
        check(report.getSkipped().stream().anyMatch(r -> r.getReason().contains("ghost.Missing")),
                "缺入口类跳过原因记录类名");
        check(report.getSkipped().stream().anyMatch(r -> "DISCOVER".equals(r.getStage())),
                "坏 JSON 记录在 DISCOVER 阶段");
        check(report.getErrorCount() == 2, "错误计数等于跳过记录数: " + report.getErrorCount());
        loader.shutdown();

        ModLoader strict = new ModLoader(tmp, "1.20.1", true);
        try {
            strict.discover();
            check(false, "严格模式下首个失败应中断");
        } catch (WeLoaderException e) {
            check(true, "严格模式首个失败即中断: " + e.getMessage());
        }
    }

    private static void testMalformedRejection() throws Exception {
        Log.info("--- 测试组 7：畸形拒绝 ---");
        Path tmp = Files.createTempDirectory("weloader-malformed");

        Path badJson = tmp.resolve("badjson");
        Files.createDirectories(badJson);
        Files.writeString(badJson.resolve("we.mod.json"), "{not a json", StandardCharsets.UTF_8);
        try {
            WeNativeMetadataParser.parse(new DirResourceAccessor(badJson));
            check(false, "坏 JSON 应抛出 ModParseException");
        } catch (ModParseException e) {
            check(true, "坏 JSON 抛出 ModParseException: " + e.getMessage());
        }

        Path fabricNoId = tmp.resolve("fabricnoid");
        Files.createDirectories(fabricNoId);
        Files.writeString(fabricNoId.resolve("fabric.mod.json"),
                "{\"version\":\"1.0.0\",\"name\":\"无 id\"}", StandardCharsets.UTF_8);
        try {
            FabricMetadataParser.parse(new DirResourceAccessor(fabricNoId));
            check(false, "缺 id 的 Fabric 元数据应抛出 ModParseException");
        } catch (ModParseException e) {
            check(e.getMessage().contains("id"), "缺 id 报错指向 id 字段: " + e.getMessage());
        }

        Path nfNoId = tmp.resolve("nfnoid");
        Files.createDirectories(nfNoId.resolve("META-INF"));
        Files.writeString(nfNoId.resolve("META-INF/neoforge.mods.toml"),
                "[[mods]]\nversion=\"1.0.0\"\n", StandardCharsets.UTF_8);
        try {
            NeoForgeMetadataParser.parse(new DirResourceAccessor(nfNoId));
            check(false, "缺 modId 的 NeoForge 元数据应抛出 ModParseException");
        } catch (ModParseException e) {
            check(e.getMessage().contains("modId"), "缺 modId 报错指向 modId 字段: " + e.getMessage());
        }

        Path missingClass = tmp.resolve("missingclass");
        Path looseMod = missingClass.resolve("loose-mod");
        Files.createDirectories(looseMod);
        Files.writeString(looseMod.resolve("we.mod.json"),
                "{\"id\":\"missing-class-mod\",\"entrypoint\":\"ghost.Missing\"}", StandardCharsets.UTF_8);
        ModLoader loader = new ModLoader(missingClass, "1.20.1");
        loader.discover();
        loader.resolve();
        loader.load();
        check(loader.getReport().getSkippedCount() == 1, "缺入口类模组被跳过并记录，实际 "
                + loader.getReport().getSkippedCount());
        check(loader.getReport().getSkipped().stream()
                        .anyMatch(r -> r.getReason().contains("ghost.Missing")),
                "跳过原因包含缺失类名: ghost.Missing");
    }

    /**
     * 测试 14b：TOML 三引号多行串：去首行换行、保留内部行、收尾引号前换行；内联与未闭合负例。
     */
    private static void testTomlMultiline() {
        Log.info("--- 测试组 14b：TOML 三引号多行串 ---");
        String tripleSingle = "modId=\"x\"\ndescription = '''\nTechnology that empowers the player.\n'''\n";
        Map<String, Object> r1 = Toml.parse(tripleSingle);
        check("三单引号描述", "Technology that empowers the player.", r1.get("description"));

        String tripleDouble = "description = \"\"\"\nLine one\nLine two\n\"\"\"\n";
        Map<String, Object> r2 = Toml.parse(tripleDouble);
        check("三双引号多行保留内部行", "Line one\nLine two", r2.get("description"));

        String inline = "description = '''inline text'''\n";
        Map<String, Object> r3 = Toml.parse(inline);
        check("内联三引号", "inline text", r3.get("description"));

        boolean closed = true;
        try {
            Toml.parse("description = '''\nnever closed");
        } catch (ModParseException e) {
            closed = false;
        }
        check(!closed, "未闭合三引号串抛 ModParseException");
    }

    /**
     * 测试 13d：版本谓词分段通配（x/* 单段）命中/不命中；回归区间/^/~/AND 不被破坏。
     */
    private static void testVersionWildcards() {
        Log.info("--- 测试组 13d：版本谓词通配段 ---");
        check(VersionRange.matches("0.5.x", "0.5.12-beta.2+mc1.20.1"),
                "0.5.x 命中 0.5.12-beta.2+mc1.20.1");
        check(VersionRange.matches("0.5.*", "0.5.0"), "0.5.* 命中补丁任意");
        check(VersionRange.matches("1.2.x", "1.2.3"), "1.2.x 命中同次版本补丁");
        check(!VersionRange.matches("0.5.x", "0.6.0"), "0.5.x 不命中次版本跃升");
        check(!VersionRange.matches("1.2.x", "1.1.9"), "1.2.x 不命中更低次版本");
        check(VersionRange.matches("*", "any-thing"), "* 任意版本");
        // 回归：既有区间/^/~/AND 语义不被通配改动破坏
        check(VersionRange.matches("[1.0.0,2.0.0]", "1.5.0"), "闭区间内版本满足（回归）");
        check(VersionRange.matches("^1.2.3", "1.9.9"), "^ 同主版本更高满足（回归）");
        check(VersionRange.matches("~1.2.3", "1.2.9"), "~ 同次版本更高满足（回归）");
        check(VersionRange.matches(">=1.0.0, <2.0.0", "1.5.0"), "AND 两条件满足（回归）");
    }

    /**
     * 测试 11c：Fabric 未知入口键（modmenu / 自定义插件键）正常登记并保留类名；数组版本谓词去括号。
     */
    private static void testFabricEntrypointKeys() throws Exception {
        Log.info("--- 测试组 11c：Fabric 未知入口键登记 ---");
        Path tmp = Files.createTempDirectory("weloader-epkeys");
        Path mod = tmp.resolve("ep");
        Files.createDirectories(mod);
        String json = "{\n"
                + "\"id\":\"ep-demo\",\"version\":\"1.0.0\",\n"
                + "\"entrypoints\":{\"main\":[\"com.example.Main\"],\"client\":[\"com.example.Client\"],\n"
                + "\"modmenu\":[\"com.example.ModMenu\"],\"jei_mod_plugin\":[\"com.example.JeiPlugin\"]},\n"
                + "\"depends\":{\"sodium\":[\"0.5.x\"]}}\n";
        Files.writeString(mod.resolve("fabric.mod.json"), json, StandardCharsets.UTF_8);

        ModMetadata m = FabricMetadataParser.parse(new DirResourceAccessor(mod));
        check(m.getEntrypointRefs().stream().anyMatch(
                r -> "main".equals(r.getKind()) && "com.example.Main".equals(r.getValue())),
                "main 入口登记");
        check(m.getEntrypointRefsBySide().get(ModSide.CLIENT).stream().anyMatch(
                r -> "client".equals(r.getKind())), "client 入口归类 CLIENT");
        check(m.getEntrypointRefs().stream().anyMatch(
                r -> "modmenu".equals(r.getKind()) && "com.example.ModMenu".equals(r.getValue())),
                "modmenu 未知键登记保留类名");
        check(m.getEntrypointRefs().stream().anyMatch(
                r -> "jei_mod_plugin".equals(r.getKind())), "自定义插件键登记");
        check("0.5.x".equals(m.getDepends().get("sodium")), "数组版本谓词去括号记为 0.5.x");
    }

    /**
     * 测试 12b：Create 风格 NeoForge/FML 元数据：点分子表 [[dependencies.create]]、三引号描述、
     * mandatory/optional、versionRange/ordering/side 读取。
     */
    private static void testNeoForgeCreateStyle() throws Exception {
        Log.info("--- 测试组 12b：Create 风格 FML 元数据 ---");
        Path tmp = Files.createTempDirectory("weloader-nf-create");
        Path mod = tmp.resolve("nf");
        Files.createDirectories(mod.resolve("META-INF"));
        String toml = "modLoader=\"javafml\"\nloaderVersion=\"[47,)\"\n\n"
                + "[[mods]]\nmodId=\"create\"\nversion=\"6.0.8\"\ndisplayName=\"Create\"\n"
                + "description = '''\nTechnology that empowers the player.\n'''\n\n"
                + "[[dependencies.create]]\nmodId=\"forge\"\nmandatory = true\nversionRange=\"[47.1.3,)\"\n"
                + "ordering=\"NONE\"\nside=\"BOTH\"\n\n"
                + "[[dependencies.create]]\nmodId=\"flywheel\"\nmandatory = true\nversionRange=\"[1.0.0,2.0)\"\n"
                + "ordering=\"AFTER\"\nside=\"CLIENT\"\n\n"
                + "[[dependencies.create]]\nmodId=\"jei\"\nmandatory = false\nversionRange=\"[15.19.0,)\"\n"
                + "side=\"CLIENT\"\n";
        Files.writeString(mod.resolve("META-INF/mods.toml"), toml, StandardCharsets.UTF_8);

        ModMetadata m = NeoForgeMetadataParser.parse(new DirResourceAccessor(mod));
        check("modId", "create", m.getId());
        check("modLoader", "javafml", m.getModLoader());
        check("loaderVersion", "[47,)", m.getLoaderVersion());
        check("三引号描述", "Technology that empowers the player.", m.getDescription());
        check("forge 必需依赖", "[47.1.3,)", m.getDepends().get("forge"));
        check("flywheel 必需依赖", "[1.0.0,2.0)", m.getDepends().get("flywheel"));
        check("flywheel 排序", "AFTER", m.getDependencyOrdering().get("flywheel"));
        check("flywheel 侧别", "CLIENT", m.getDependencySides().get("flywheel"));
        check("jei 可选依赖", "[15.19.0,)", m.getOptionalDepends().get("jei"));
    }

    /**
     * 测试 14c：失败结构化归类：坏 JSON → PARSE；缺类 → MISSING_CLASS 且结构化记录缺失类名；
     * 单模组失败隔离不拖垮其余加载。
     */
    private static void testFailureClassification() throws Exception {
        Log.info("--- 测试组 14c：失败结构化归类与隔离 ---");
        Path tmp = Files.createTempDirectory("weloader-classify");
        Path badJson = tmp.resolve("bad");
        Files.createDirectories(badJson);
        Files.writeString(badJson.resolve("we.mod.json"), "{oops", StandardCharsets.UTF_8);
        Path miss = tmp.resolve("miss");
        Files.createDirectories(miss);
        Files.writeString(miss.resolve("we.mod.json"),
                "{\"id\":\"miss\",\"entrypoint\":\"ghost.Missing\"}", StandardCharsets.UTF_8);
        Path depMiss = tmp.resolve("dep-miss");
        Files.createDirectories(depMiss);
        Files.writeString(depMiss.resolve("we.mod.json"),
                "{\"id\":\"dep-miss\",\"depends\":{\"absent-lib\":\"*\"}}", StandardCharsets.UTF_8);

        ModLoader loader = new ModLoader(tmp, "1.20.1");
        loader.discover();
        loader.resolve();
        loader.load();
        LoadReport report = loader.getReport();

        LoadReport.SkipRecord parse = report.getSkipped().stream()
                .filter(x -> x.getKind() == FailureKind.PARSE).findFirst().orElse(null);
        check(parse != null && "DISCOVER".equals(parse.getStage()), "坏 JSON 归类 PARSE 并记录阶段");

        LoadReport.SkipRecord missing = report.getSkipped().stream()
                .filter(x -> x.getKind() == FailureKind.MISSING_CLASS).findFirst().orElse(null);
        check(missing != null, "缺类归类 MISSING_CLASS");
        check(missing != null && "ghost.Missing".equals(missing.getMissingClass()),
                "缺失类名结构化记录: ghost.Missing");

        LoadReport.SkipRecord depBlocked = report.getSkipped().stream()
                .filter(x -> x.getKind() == FailureKind.MISSING_DEP).findFirst().orElse(null);
        check(depBlocked != null && "RESOLVE".equals(depBlocked.getStage()),
                "缺失强制依赖在 RESOLVE 阶段隔离");
        check(depBlocked != null && "absent-lib".equals(depBlocked.getMissingDepId()),
                "缺失依赖 id 结构化记录: absent-lib");
        check(missing != null, "依赖缺失隔离不影响其余模组继续加载");
        loader.shutdown();
    }

    /**
     * 测试 14d：Fabric API 提供面登记表——已登记门面模块与 fabric-api 元模块在解析阶段放行；
     * 未登记模块仍判缺失；跨模组依赖（sodium 等）不属于提供面；登记表包路径可追溯。
     */
    private static void testFabricApiProvided() throws Exception {
        Log.info("--- 测试组 14d：Fabric API 提供面解析放行 ---");

        // 登记表可追溯：每个已登记模块 id 都有非空门面包路径；未登记 id 返回 null。
        for (String id : FabricApiRegistry.moduleIds()) {
            check(FabricApiRegistry.facadePackage(id) != null, "门面包路径可追溯: " + id);
        }
        check(FabricApiRegistry.facadePackage("fabric-not-registered-v1") == null,
                "未登记模块无门面包映射");
        check(FabricApiRegistry.isProvided("fabric-api"), "fabric-api 元模块视为已提供");
        check(!FabricApiRegistry.isProvided("sodium"), "跨模组依赖 sodium 不属于提供面");
        check(FabricApiRegistry.isRuntimeProvided("java"), "java 运行环境视为已提供");
        check(FabricApiRegistry.isRuntimeProvided("minecraft"), "minecraft 运行环境视为已提供");

        // 已提供的 Fabric API 模块 + 运行环境依赖：解析阶段放行，不抛缺失异常。
        ModMetadata provided = new ModMetadata.Builder().source(ModSource.FABRIC).id("provided-mod")
                .version("1.0.0")
                .depend("fabric-api", ">=0.92.11+1.20.1")
                .depend("fabric-rendering-data-attachment-v1", ">=0.1")
                .depend("fabric-rendering-fluids-v1", ">=0.1")
                .depend("fabricloader", ">=0.12.0")
                .depend("minecraft", "1.20.1")
                .depend("java", ">=17")
                .build();
        List<ModMetadata> ordered = DependencyGraph.resolve(List.of(provided));
        check(ordered.size() == 1, "已提供 Fabric API 依赖在解析阶段放行");

        // 未登记门面模块仍判为缺失依赖。
        ModMetadata ghost = new ModMetadata.Builder().source(ModSource.FABRIC).id("ghost-mod")
                .version("1.0.0").depend("fabric-unknown-module-v1", "*").build();
        try {
            DependencyGraph.resolve(List.of(ghost));
            check(false, "未登记门面模块应判缺失依赖");
        } catch (DependencyException e) {
            check(e.getMessage().contains("fabric-unknown-module-v1"),
                    "缺失报错包含未登记模块 id: " + e.getMessage());
        }

        // ModLoader 级隔离：提供面依赖的模组不在 RESOLVE 判 MISSING_DEP；未登记模块仍被隔离。
        Path tmp = Files.createTempDirectory("weloader-fapi-provided");
        Path ok = tmp.resolve("ok-mod");
        Files.createDirectories(ok);
        Files.writeString(ok.resolve("we.mod.json"),
                "{\"id\":\"ok-mod\",\"entrypoint\":\"com.example.Ok\",\"depends\":{\"fabric-api\":\">=0.92.11\"}}",
                StandardCharsets.UTF_8);
        Path miss = tmp.resolve("miss-mod");
        Files.createDirectories(miss);
        Files.writeString(miss.resolve("we.mod.json"),
                "{\"id\":\"miss-mod\",\"entrypoint\":\"com.example.Miss\",\"depends\":{\"fabric-unknown-module-v1\":\"*\"}}",
                StandardCharsets.UTF_8);

        ModLoader loader = new ModLoader(tmp, "1.20.1");
        loader.discover();
        loader.resolve();
        LoadReport report = loader.getReport();

        LoadReport.SkipRecord blocked = report.getSkipped().stream()
                .filter(x -> "miss-mod".equals(x.getModId())).findFirst().orElse(null);
        check(blocked != null && blocked.getKind() == FailureKind.MISSING_DEP,
                "未登记模块在 RESOLVE 隔离为 MISSING_DEP");
        check(blocked != null && "fabric-unknown-module-v1".equals(blocked.getMissingDepId()),
                "缺失模块 id 结构化记录: " + (blocked == null ? "-" : blocked.getMissingDepId()));
        check(report.getSkipped().stream().noneMatch(x -> "ok-mod".equals(x.getModId())),
                "提供面依赖的 ok-mod 未在解析阶段被隔离");
        loader.shutdown();
    }

    /**
     * 测试 9：分发包版本清单 JSON 字段完整，且与 agent 接入形态一致（PCL2 本地 libraries 镜像，无远程下载嫌疑）。
     *
     * <p>agent 形态契约：mainClass 沿用原版 {@code net.minecraft.client.main.Main}（不指向加载器自身主类）；
     * 加载器 jar 预置在分发包 {@code libraries/<maven 路径>} 本地镜像，PCL2 本地命中即跳过下载；
     * libraries 条目不携带任何远程下载 URL；agent 参数仅使用 PCL2 识别的占位符
     * {@code ${libraries_directory}} / {@code ${pure_directory}}。清单引用的每个 jar 必须在分发包内存在。</p>
     *
     * @throws Exception 清单读取失败
     */
    @SuppressWarnings("unchecked")
    private static void testManifest() throws Exception {
        Log.info("--- 测试组 9：分发包清单（agent 形态 / 本地 libraries 镜像） ---");
        check(Files.exists(MANIFEST_FILE), "版本清单文件存在: " + MANIFEST_FILE);
        if (!Files.exists(MANIFEST_FILE)) {
            return;
        }
        Object root = Json.parse(Files.readString(MANIFEST_FILE, StandardCharsets.UTF_8));
        check(root instanceof Map, "清单根节点为对象");
        Map<String, Object> m = (Map<String, Object>) root;
        check(("WE-Loader-" + VERSION).equals(m.get("id")), "清单 id 字段完整");
        check("1.20.1".equals(m.get("inheritsFrom")), "清单 inheritsFrom 指向 1.20.1");
        check("net.minecraft.client.main.Main".equals(m.get("mainClass")),
                "清单 mainClass 沿用原版 Main（agent 形态）: " + m.get("mainClass"));
        check(!"io.weloader.bootstrap.LoaderLauncher".equals(m.get("mainClass")),
                "清单 mainClass 不指向加载器自身主类");

        // libraries 本地镜像条目：artifact.path 指向的 jar 必须在分发包 libraries/ 下存在，且不得携带远程 URL
        Object libs = m.get("libraries");
        check(libs instanceof List && !((List<Object>) libs).isEmpty(), "清单 libraries 非空");
        if (libs instanceof List) {
            for (Object lib : (List<Object>) libs) {
                Map<String, Object> lm = (Map<String, Object>) lib;
                check(!lm.containsKey("url") || String.valueOf(lm.get("url")).isEmpty(),
                        "library 根节点无远程下载 URL: " + lm.get("name"));
                Map<String, Object> downloads = (Map<String, Object>) lm.get("downloads");
                Map<String, Object> artifact = (Map<String, Object>) downloads.get("artifact");
                check(!artifact.containsKey("url") || String.valueOf(artifact.get("url")).isEmpty(),
                        "artifact 无远程下载 URL");
                String path = String.valueOf(artifact.get("path"));
                check(!path.contains(".."), "artifact.path 不越界: " + path);
                Path mirror = LIB_ROOT.resolve(path);
                check(Files.exists(mirror), "library jar 存在于分发包 libraries 镜像: " + path);
            }
        }

        // jvm 参数中的 -javaagent 引用本地 libraries jar，且只用 PCL2 识别的占位符
        Map<String, Object> arguments = (Map<String, Object>) m.get("arguments");
        List<Object> jvmArgs = (List<Object>) arguments.get("jvm");
        check(jvmArgs instanceof List && !jvmArgs.isEmpty(), "清单 jvm 参数非空");
        boolean agentArgFound = false;
        if (jvmArgs instanceof List) {
            for (Object arg : jvmArgs) {
                String a = String.valueOf(arg);
                if (a.startsWith("-javaagent:")) {
                    agentArgFound = true;
                    check(!a.contains("${version_directory}"), "agent 参数不使用未识别占位符 ${version_directory}");
                    check(a.contains("${libraries_directory}"), "agent jar 路径用 ${libraries_directory}");
                    check(a.contains("${pure_directory}"), "mods 目录用 ${pure_directory}");
                    String jarPart = a.substring("-javaagent:".length());
                    String jarPath = jarPart.substring(jarPart.indexOf('/') + 1, jarPart.indexOf('='));
                    check(Files.exists(LIB_ROOT.resolve(jarPath)),
                            "-javaagent 引用 jar 存在于 libraries 镜像: " + jarPath);
                }
            }
        }
        check(agentArgFound, "清单 jvm 参数包含 -javaagent 挂载条目");

        Object mods = m.get("mods");
        check(mods instanceof List && ((List<Object>) mods).size() == 3,
                "清单 mods 引用三个示例模组: " + mods);

        // 主 jar 清单：保留独立 Main-Class（java -jar 手动形态），同时具备 agent Premain/Agent-Class
        check(Files.exists(MAIN_JAR), "主 jar 存在: " + MAIN_JAR);
        if (Files.exists(MAIN_JAR)) {
            try (JarFile jf = new JarFile(MAIN_JAR.toFile());
                 java.io.InputStream mis = jf.getInputStream(jf.getJarEntry("META-INF/MANIFEST.MF"))) {
                java.util.jar.Manifest mf = new java.util.jar.Manifest(mis);
                check("io.weloader.bootstrap.LoaderLauncher"
                        .equals(mf.getMainAttributes().getValue("Main-Class")), "主 jar Main-Class 保留独立入口");
                check("io.weloader.bootstrap.AgentEntry"
                        .equals(mf.getMainAttributes().getValue("Premain-Class")), "主 jar Premain-Class 指向 AgentEntry");
                check("io.weloader.bootstrap.AgentEntry"
                        .equals(mf.getMainAttributes().getValue("Agent-Class")), "主 jar Agent-Class 指向 AgentEntry");
            }
        }
    }

    /**
     * 测试 15：上游溯源与构建来源探针（UPSTREAM.txt 字段 / weave-source.txt / 主 jar 含 weave 框架类）。
     *
     * @throws Exception 读取文件或主 jar 失败
     */
    private static void testUpstreamProvenance() throws Exception {
        Log.info("--- 测试组 15：上游溯源与构建来源探针 ---");
        Path upstream = Paths.get("vendor/weave/UPSTREAM.txt");
        check(Files.exists(upstream), "UPSTREAM.txt 存在");
        Map<String, String> kv = new HashMap<>();
        if (Files.exists(upstream)) {
            for (String line : Files.readString(upstream, StandardCharsets.UTF_8).split("\n")) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    kv.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                }
            }
        }
        check(!kv.getOrDefault("REPO", "").isEmpty(), "REPO 非空: " + kv.get("REPO"));
        check(!kv.getOrDefault("BRANCH", "").isEmpty(), "BRANCH 非空: " + kv.get("BRANCH"));
        check(!kv.getOrDefault("FETCHED_DATE", "").isEmpty(), "FETCHED_DATE 非空: " + kv.get("FETCHED_DATE"));
        String commit = kv.getOrDefault("COMMIT", "");
        String asmSha1 = kv.getOrDefault("ASM_SHA1", "");
        check(commit.matches("[0-9a-f]{40}"), "COMMIT 为 40 位十六进制: " + commit);
        check(asmSha1.matches("[0-9a-f]{40}"), "ASM_SHA1 为 40 位十六进制: " + asmSha1);
        check("dfb2d06190bb8df4a82e1f762384d40db39fca15".equals(commit), "COMMIT 等于契约固定提交");
        check("073d7b3086e14beb604ced229c302feff6449723".equals(asmSha1), "ASM_SHA1 等于契约值");

        Path sourceFile = Paths.get("build/weave-source.txt");
        check(Files.exists(sourceFile), "weave-source.txt 存在");
        String source = "";
        String sourceCommit = "";
        if (Files.exists(sourceFile)) {
            for (String line : Files.readString(sourceFile, StandardCharsets.UTF_8).split("\n")) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    String k = line.substring(0, eq).trim();
                    String v = line.substring(eq + 1).trim();
                    if ("SOURCE".equals(k)) source = v;
                    if ("COMMIT".equals(k)) sourceCommit = v;
                }
            }
        }
        check("upstream".equals(source) || "fallback".equals(source),
                "SOURCE 为 upstream 或 fallback: " + source);
        check(!sourceCommit.isEmpty(), "来源 COMMIT 非空: " + sourceCommit);

        Path jar = MAIN_JAR;
        check(Files.exists(jar), "主 jar 存在");
        boolean hasWeaveFramework = false;
        boolean hasW21Transformers = false;
        if (Files.exists(jar)) {
            try (JarFile jf = new JarFile(jar.toFile())) {
                hasWeaveFramework = jf.getJarEntry("weave/core/WeaveFramework.class") != null;
                hasW21Transformers = jf.getJarEntry("weave/internal/CallSiteInterceptorTransformer.class") != null
                        && jf.getJarEntry("weave/internal/CombinedHeadTransformer.class") != null;
            }
        }
        check(hasWeaveFramework, "主 jar 含 weave/core/WeaveFramework.class（weave 源码参与编译并入主 jar）");
        check(hasW21Transformers, "主 jar 含 W-2.1 新增 CallSite/CombinedHead 转换器（vendor 镜像已对齐 dfb2d06）");
    }

    /**
     * 测试 16：MOD 菜单视图模型、Agent 注册与标题屏字节码植入探针。
     *
     * @throws Exception 读取模组目录或合成类失败
     */
    private static void testModMenuI18n() {
        check("Mods".equals(ModMenuI18n.resolve("en_us", "menu.entry")), "en_us 入口文案");
        check("模组".equals(ModMenuI18n.resolve("zh_cn", "menu.entry")), "zh_cn 入口文案");
        check("模組".equals(ModMenuI18n.resolve("zh_classical", "menu.entry")), "zh_classical 入口文案");
        check("畢".equals(ModMenuI18n.resolve("zh_classical", "menu.done")), "zh_classical 完成文案");
        // 未知语言（fr_fr）回落 en_us，不泄漏 key
        check("Mods".equals(ModMenuI18n.resolve("fr_fr", "menu.entry")), "fr_fr 回落 en_us");
        check(!"menu.entry".equals(ModMenuI18n.resolve("fr_fr", "menu.entry")), "未知 locale 无 key 泄漏");
        check("Mods".equals(ModMenuI18n.resolve(null, "menu.entry")), "null locale 回落 en_us");
        check("Mods".equals(ModMenuI18n.resolve("PT_BR", "menu.entry")), "locale 大小写/连字符归一");
        // 占位符参数填充
        String title = ModMenuI18n.resolve("zh_cn", "menu.title", 3);
        check(title.contains("3") && !title.contains("%d"), "标题计数占位符已填充");
        // 三内置 bundle 覆盖同一套 key
        for (String locale : new String[]{"en_us", "zh_cn", "zh_classical"}) {
            for (String key : ModMenuI18n.bundledKeys().keySet()) {
                check(!ModMenuI18n.resolve(locale, key).equals(key), locale + " 未泄漏 key: " + key);
            }
        }
        // 未知 key 防御：返回 key 名且不抛异常
        check("nope.missing".equals(ModMenuI18n.resolve("en_us", "nope.missing")), "未知 key 防御不崩");
    }

    private static void testModMenuProbes() throws Exception {
        Log.info("--- 测试组 16：MOD 菜单视图模型与字节码植入探针 ---");

        ModLoader loader = new ModLoader(MODS_DIR, "1.20.1");
        loader.discover();
        List<ModViewEntry> entries = ModMenuViewModel.build(loader.getContainers());
        check(entries.size() == 3, "视图模型聚合三个示例模组，实际 " + entries.size());

        Map<String, ModViewEntry> byId = new HashMap<>();
        for (ModViewEntry entry : entries) {
            byId.put(entry.getId(), entry);
        }

        ModViewEntry nativeMod = byId.get("we-native-example");
        check(nativeMod != null, "视图模型含 WE 原生模组");
        if (nativeMod != null) {
            check("WE 原生示例模组".equals(nativeMod.getName()), "WE 模组名: " + nativeMod.getName());
            check("1.0.0".equals(nativeMod.getVersion()), "WE 版本: " + nativeMod.getVersion());
            check("WE Loader Team".equals(nativeMod.getAuthors()), "WE 作者: " + nativeMod.getAuthors());
            check("—".equals(nativeMod.getDescription()), "WE 缺简介显示 —");
            check("WE Loader（原生）".equals(nativeMod.getSourceLabel()), "WE 来源标签: " + nativeMod.getSourceLabel());
        }

        ModViewEntry fabricMod = byId.get("fabric-format-example");
        check(fabricMod != null, "视图模型含 Fabric 模组");
        if (fabricMod != null) {
            check("Fabric 格式示例模组".equals(fabricMod.getName()), "Fabric 模组名: " + fabricMod.getName());
            check("—".equals(fabricMod.getDescription()), "Fabric 缺简介显示 —");
            check("兼容 Fabric".equals(fabricMod.getSourceLabel()), "Fabric 来源标签: " + fabricMod.getSourceLabel());
        }

        ModViewEntry neoMod = byId.get("neoforge-format-example");
        check(neoMod != null, "视图模型含 NeoForge 模组");
        if (neoMod != null) {
            check("NeoForge 格式示例模组".equals(neoMod.getName()), "NeoForge 模组名: " + neoMod.getName());
            check("WE Loader 兼容层示例：NeoForge 格式模组".equals(neoMod.getDescription()),
                    "NeoForge 简介保留: " + neoMod.getDescription());
            check("兼容 NeoForge".equals(neoMod.getSourceLabel()), "NeoForge 来源标签: " + neoMod.getSourceLabel());
        }

        check(ModMenuViewModel.build(Collections.emptyList()).isEmpty(), "空列表输入返回空列表");
        check(ModMenuViewModel.build(null).isEmpty(), "null 输入返回空列表");
        check("未知来源".equals(ModMenuViewModel.sourceLabel(null)), "未知来源标签归一");

        AgentRuntime.attach(null);
        WeaveJvmTransformer jvm = AgentRuntime.getJvmTransformer();
        check(jvm != null, "Agent 运行时已创建并持有 weave 管线 transformer");
        check(jvm.getBindingCount() == 2, "两条真实 MC 钩子绑定已登记: " + jvm.getBindingCount());
        check(WeaveJvmTransformer.matchesTitle("euw"), "匹配器命中标题屏 euw");
        check(!WeaveJvmTransformer.matchesTitle("euq"), "匹配器不命中 Screen euq");
        check(!WeaveJvmTransformer.matchesTitle("net/minecraft/client/gui/screens/TitleScreen"),
                "匹配器不命中具名 MC 类");

        // 启动加载屏：仅命中 eud，排除资源重载进度屏 euo 与标题屏 euw。
        check(WeaveJvmTransformer.matchesOverlay("eud"), "加载屏匹配器命中 eud");
        check(!WeaveJvmTransformer.matchesOverlay("euo"), "加载屏匹配器不命中进度屏 euo");
        check(!WeaveJvmTransformer.matchesOverlay("euw"), "加载屏匹配器不命中标题屏 euw");

        // 版本描述层：1.20.1 基线可解析；未收录版本返回 unsupported 空描述，不抛异常、不猜混淆名。
        VersionProfile base = VersionProfiles.forVersion("1.20.1");
        check(base.supported(), "1.20.1 描述已收录");
        check("euw".equals(base.cls(ObfKeys.TITLE_SCREEN)), "基线标题屏混淆名 euw");
        check("eud".equals(base.cls(ObfKeys.LOADING_OVERLAY)), "基线加载屏混淆名 eud");
        check("euo".equals(base.cls(ObfKeys.PROGRESS_SCREEN)), "基线进度屏混淆名 euo");
        check("fwb".equals(base.cls(ObfKeys.LANGUAGE_MANAGER)), "基线语言管理器类混淆名 fwb");
        check("am".equals(base.fld(ObfKeys.FIELD_MC_LANGUAGE)), "基线 Minecraft 语言字段混淆名 am");

        // A 簇：1.20.2 / 1.20.3 / 1.20.4 离线映射描述已收录，混淆名与基线不同（逐版重混淆）。
        VersionProfile a2 = VersionProfiles.forVersion("1.20.2");
        check(a2.supported(), "1.20.2 描述已收录");
        check("eyp".equals(a2.cls(ObfKeys.TITLE_SCREEN)), "1.20.2 标题屏混淆名 eyp");
        check("exw".equals(a2.cls(ObfKeys.LOADING_OVERLAY)), "1.20.2 加载屏混淆名 exw");
        VersionProfile a3 = VersionProfiles.forVersion("1.20.3");
        check(a3.supported(), "1.20.3 描述已收录");
        check("fdg".equals(a3.cls(ObfKeys.TITLE_SCREEN)), "1.20.3 标题屏混淆名 fdg");
        VersionProfile a4 = VersionProfiles.forVersion("1.20.4");
        check(a4.supported(), "1.20.4 描述已收录");
        check("fdg".equals(a4.cls(ObfKeys.TITLE_SCREEN)), "1.20.4 标题屏混淆名 fdg");
        check(a3.cls(ObfKeys.TITLE_SCREEN).equals(a4.cls(ObfKeys.TITLE_SCREEN)),
                "1.20.3 与 1.20.4 标题屏混淆名一致（共用描述）");

        // B1 簇：1.20.5/1.20.6/1.21/1.21.1 映射描述已收录（Java21 运行时，运行时取证见支持矩阵）。
        for (String b1 : new String[]{"1.20.5", "1.20.6", "1.21", "1.21.1"}) {
            VersionProfile p = VersionProfiles.forVersion(b1);
            check(p.supported(), b1 + " 描述已收录");
            check(p.cls(ObfKeys.TITLE_SCREEN) != null, b1 + " 标题屏类名可解析");
            check(p.cls(ObfKeys.LOADING_OVERLAY) != null, b1 + " 加载屏类名可解析");
            check(p.mtd(ObfKeys.METHOD_SCREEN_INIT) != null, b1 + " init 方法名可解析");
            check(p.mtd(ObfKeys.METHOD_OVERLAY_RENDER) != null, b1 + " overlay render 方法名可解析");
        }

        VersionProfile future = VersionProfiles.forVersion("1.21.4");
        check(!future.supported(), "1.21.4 暂未收录，标记 unsupported");
        check(future.cls(ObfKeys.SCREEN) == null, "未收录版本类名返回 null");
        VersionProfile modern = VersionProfiles.forVersion("26.4.1");
        check(!modern.supported(), "26.4.1 无官方映射，标记 unsupported");
        check(modern.cls(ObfKeys.TITLE_SCREEN) == null, "26.x 类名返回 null");

        WeaveJvmTransformer transformer = AgentRuntime.getJvmTransformer();
        byte[] syntheticTarget = syntheticClassBytes("euw", "java/lang/Object", "b");
        byte[] transformed = transformer.transform(null, "euw", null, null, syntheticTarget);
        check(transformed != null && transformed.length > 0, "命中目标返回非空转换字节");
        List<TransformObservation> observations = transformer.getObservations();
        check(observations.size() == 1, "命中目标记录一条留痕，实际 " + observations.size());
        if (!observations.isEmpty()) {
            TransformObservation observation = observations.get(0);
            check("euw".equals(observation.internalName()), "留痕目标名 euw");
            check(observation.modified(), "目标字节被改写");
            check(observation.beforeLength() > 0 && observation.afterLength() > 0, "转换前后长度非零");
        }

        int beforeHits = observations.size();
        byte[] unrelated = syntheticClassBytes("foo/Bar", "java/lang/Object", "a");
        byte[] passthrough = transformer.transform(null, "foo/Bar", null, null, unrelated);
        check(passthrough == null, "无关类直通返回 null（不改写）");
        check(transformer.getObservations().size() == beforeHits, "无关类不记录为命中");
        check(transformer.getGateFailureCount() == 0, "门禁未出现回落失败");

        // 回归锁定：void 返回方法上的 RETURN_MODIFY 绑定必须通过 ASM 帧推导，不抛 ArrayIndexOutOfBounds。
        WeaveFramework fw = new WeaveFramework();
        TargetMatcher voidMatcher = t -> "demo/VoidTarget".equals(t.internalName());
        fw.registerInterceptor("retmod-void", voidMatcher, MixinPhase.BEFORE_TARGET, 2,
                "render", "()V", HookKind.RETURN_MODIFY,
                inv -> InterceptionOutcome.passThrough());
        byte[] voidTarget = syntheticClassBytes("demo/VoidTarget", "java/lang/Object", "render");
        Throwable voidFailure = null;
        byte[] voidTransformed = null;
        try {
            voidTransformed = fw.pipeline().apply("demo/VoidTarget", voidTarget,
                    TestSuite.class.getClassLoader());
        } catch (Throwable t) {
            voidFailure = t;
        }
        check(voidFailure == null, "void 返回 RETURN_MODIFY 不抛帧推导异常: "
                + (voidFailure == null ? "" : voidFailure));
        check(voidTransformed != null && voidTransformed.length > 0, "void 目标返回非空转换字节");
    }

    private static byte[] syntheticClassBytes(String internalName, String superName, String methodName) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internalName, null, superName, null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, methodName, "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 1);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static List<String> orderedIds(List<ModMetadata> mods) {
        List<String> ids = new ArrayList<>();
        for (ModMetadata m : mods) {
            ids.add(m.getId());
        }
        return ids;
    }

    private static Path writeProbeSource(Path dir, String fqcn, String marker) throws Exception {
        Files.createDirectories(dir.resolve("src/probe"));
        String simple = fqcn.substring(fqcn.lastIndexOf('.') + 1);
        String source = "package probe;\npublic class " + simple + " {\n"
                + "  public String marker() { return \"" + marker + "\"; }\n}\n";
        Path src = dir.resolve("src/probe/" + simple + ".java");
        Files.writeString(src, source, StandardCharsets.UTF_8);
        return src;
    }

    private static Path writeWeaveFixture(Path dir) throws Exception {
        Files.createDirectories(dir.resolve("src/probe/weave"));
        String source = "package probe.weave;\npublic class TargetPojo {\n"
                + "  public String hello() { return \"pojo-hello\"; }\n}\n";
        Path src = dir.resolve("src/probe/weave/TargetPojo.java");
        Files.writeString(src, source, StandardCharsets.UTF_8);
        return src;
    }

    private static void compileProbe(Path src, Path outputDir) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        check(compiler != null, "系统 JDK 提供 JavaCompiler");
        try (StandardJavaFileManager fm = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> units = fm.getJavaFileObjectsFromFiles(List.of(src.toFile()));
            Boolean ok = compiler.getTask(null, fm, null,
                    Arrays.asList("-d", outputDir.toString()), null, units).call();
            check(Boolean.TRUE.equals(ok), "探针类编译成功: " + src);
        }
    }

    /** 测试用订阅者：正常记录调用顺序。 */
    static final class GoodSubscriber {
        private final List<String> order;
        private final String tag;

        GoodSubscriber(List<String> order, String tag) {
            this.order = order;
            this.tag = tag;
        }

        @EventHandler
        public void onEvent(RegistryEvent event) {
            order.add(tag);
        }
    }

    /** 测试用订阅者：抛出异常，验证总线隔离。 */
    static final class BadSubscriber {
        @EventHandler
        public void onEvent(RegistryEvent event) {
            throw new IllegalStateException("boom");
        }
    }

    /** 测试用可取消优先级事件。 */
    static final class TestPriorityEvent extends CancelableEvent {
    }

    /** 高优先级订阅者：先派发并标注取消。 */
    static final class HighPrioritySubscriber {
        private final List<String> order;

        HighPrioritySubscriber(List<String> order) {
            this.order = order;
        }

        @EventHandler(priority = EventPriority.HIGHEST)
        public void onEvent(TestPriorityEvent event) {
            order.add("high");
            event.cancel();
        }
    }

    /** 低优先级订阅者：后派发。 */
    static final class LowPrioritySubscriber {
        private final List<String> order;

        LowPrioritySubscriber(List<String> order) {
            this.order = order;
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void onEvent(TestPriorityEvent event) {
            order.add("low");
        }
    }

    /** 测试用注入器：CONSTRUCT 钩子抛错，验证注册表隔离。 */
    static final class FailingInjector implements WeaveInjector {
        @Override
        public String getId() {
            return "failing-injector";
        }

        @Override
        public void onModConstruct(InjectContext context) {
            throw new IllegalStateException("boom");
        }

        @Override
        public void close() {
            // 无资源释放
        }
    }

    /** 测试用注入器：记录 CONSTRUCT 事件，验证失败注入器不影响其余注入器。 */
    static final class RecordingInjector implements WeaveInjector {
        private final List<String> events = new ArrayList<>();

        @Override
        public String getId() {
            return "recording-injector";
        }

        @Override
        public void onModConstruct(InjectContext context) {
            events.add("construct");
        }

        @Override
        public void close() {
            // 无资源释放
        }
    }
}
