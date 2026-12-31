package io.weloader.test;

import io.weloader.classloader.ModClassLoader;
import io.weloader.core.compat.CompatRegistry;
import io.weloader.mod.ModContainer;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSource;
import io.weloader.mod.ModState;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * beta.7 注册表门面状态位与加载探针离线断言。
 *
 * <p>覆盖：状态谓词（LOADED/INITIALIZED 算成功加载，DISCOVERED/RESOLVED/FAILED/CLOSED 不算）；
 * 成功 / 失败容器在注册表成功视图与 Fabric 门面（isModLoaded / getModContainer / getAllMods /
 * 入口容器）上的命中差异；类加载 / 查找探针留痕不抛异常。</p>
 *
 * <p>合成夹具：虚构 id 与临时目录，不加载真实 MC 类、不读取真实映射 blob。夹具结束后
 * {@link CompatRegistry#clear()} 复位。</p>
 */
public final class RegistryStateFacadeChecks {

    private RegistryStateFacadeChecks() {
    }

    private static final String OK_ID = "state-ok-mod";
    private static final String BAD_ID = "state-bad-mod";

    public static void run() throws Exception {
        checkStatePredicate();
        checkRegistryViews();
        checkFacadeFilters();
        checkLoadProbeDoesNotThrow();
    }

    /** 状态谓词正反例。 */
    private static void checkStatePredicate() {
        TestSuite.recordCheck(CompatRegistry.isSuccessfullyLoaded(ModState.LOADED),
                "isSuccessfullyLoaded(LOADED) 为 true");
        TestSuite.recordCheck(CompatRegistry.isSuccessfullyLoaded(ModState.INITIALIZED),
                "isSuccessfullyLoaded(INITIALIZED) 为 true");
        for (ModState s : new ModState[]{
                ModState.DISCOVERED, ModState.RESOLVED, ModState.FAILED, ModState.CLOSED}) {
            TestSuite.recordCheck(!CompatRegistry.isSuccessfullyLoaded(s),
                    "isSuccessfullyLoaded(" + s + ") 为 false");
        }
    }

    /** 注册表原始视图与成功视图分离。 */
    private static void checkRegistryViews() throws Exception {
        Path tempDir = Files.createTempDirectory("we-state-registry");
        ModContainer ok = container(OK_ID, ModState.LOADED);
        ok.setInstance(new Object());
        ModContainer bad = container(BAD_ID, ModState.FAILED);

        CompatRegistry.register(ok);
        CompatRegistry.register(bad);
        try {
            // 原始登记视图保留全部容器
            TestSuite.recordCheck(CompatRegistry.all().size() == 2,
                    "原始 all() 保留已登记容器（含失败），实际 " + CompatRegistry.all().size());
            // 成功视图只含 ok
            List<ModContainer> successful = CompatRegistry.successfulAll();
            TestSuite.recordCheck(successful.size() == 1 && successful.get(0) == ok,
                    "successfulAll() 仅含成功状态容器");
            TestSuite.recordCheck(CompatRegistry.successfulById(OK_ID).isPresent(),
                    "successfulById(成功 id) 命中");
            TestSuite.recordCheck(CompatRegistry.successfulById(BAD_ID).isEmpty(),
                    "successfulById(失败 id) 为空");
            TestSuite.recordCheck(CompatRegistry.isLoaded(OK_ID), "isLoaded(成功 id) 为 true");
            TestSuite.recordCheck(!CompatRegistry.isLoaded(BAD_ID), "isLoaded(失败 id) 为 false");
        } finally {
            CompatRegistry.clear();
        }
    }

    /** Fabric 门面只命中成功状态容器。 */
    private static void checkFacadeFilters() throws Exception {
        Path tempDir = Files.createTempDirectory("we-state-facade");
        ModContainer ok = container(OK_ID, ModState.INITIALIZED);
        ok.setInstance(new Object());
        ModContainer bad = container(BAD_ID, ModState.FAILED);

        CompatRegistry.register(ok);
        CompatRegistry.register(bad);
        try {
            FabricLoader loader = FabricLoader.getInstance();
            TestSuite.recordCheck(loader.isModLoaded(OK_ID), "门面 isModLoaded(成功 id) 为 true");
            TestSuite.recordCheck(!loader.isModLoaded(BAD_ID), "门面 isModLoaded(失败 id) 为 false");
            TestSuite.recordCheck(loader.getModContainer(OK_ID).isPresent(),
                    "门面 getModContainer(成功 id) 命中");
            TestSuite.recordCheck(loader.getModContainer(BAD_ID).isEmpty(),
                    "门面 getModContainer(失败 id) 为空");

            long facadeCount = loader.getAllMods().stream()
                    .filter(m -> OK_ID.equals(m.getMetadata().getId())).count();
            long badCount = loader.getAllMods().stream()
                    .filter(m -> BAD_ID.equals(m.getMetadata().getId())).count();
            TestSuite.recordCheck(facadeCount == 1 && badCount == 0,
                    "门面 getAllMods() 仅含成功容器，成功 " + facadeCount + " 失败 " + badCount);

            var entrypoints = loader.getEntrypointContainers("main", Object.class);
            TestSuite.recordCheck(entrypoints.size() == 1
                    && OK_ID.equals(entrypoints.get(0).getDefinition()),
                    "门面入口容器仅派发成功模组: " + entrypoints.size());
        } finally {
            CompatRegistry.clear();
        }
    }

    /**
     * 类加载 / 查找探针留痕：缺失自有资源与未命中 intermediary 名走既有异常路径，
     * 探针日志自身不抛异常。
     */
    private static void checkLoadProbeDoesNotThrow() throws Exception {
        ModClassLoader loader = new ModClassLoader("probe", new URL[0],
                RegistryStateFacadeChecks.class.getClassLoader());

        // findClass：自有资源缺失 → ClassNotFoundException，探针留痕不中断
        boolean missingResourceCaught = false;
        try {
            loader.findModClass("com/example/ProbeMissing");
        } catch (ClassNotFoundException e) {
            missingResourceCaught = true;
        }
        TestSuite.recordCheck(missingResourceCaught, "自有资源缺失按 ClassNotFoundException 抛出");

        // loadClass：未命中 intermediary 名，父委派翻译重试路径探针留痕不抛异常。
        // 经 Class.forName(name, false, loader) 走 JVM 内部委派到受保护 loadClass 覆写，
        // 不从测试侧反射 setAccessible（规避 java.base 模块封装）。
        boolean probeSafe = true;
        try {
            Class.forName("net.minecraft.class_1", false, loader);
        } catch (ClassNotFoundException e) {
            // 既有未命中路径，符合预期
        } catch (Throwable t) {
            probeSafe = false;
        }
        TestSuite.recordCheck(probeSafe, "loadClass 未命中 intermediary 仅走既有未命中路径，探针不抛异常");
    }

    private static ModContainer container(String id, ModState state) {
        ModMetadata meta = new ModMetadata.Builder()
                .source(ModSource.WE)
                .id(id)
                .name(id)
                .version("1.0.0")
                .authors("probe")
                .description("状态位离线夹具")
                .build();
        ModContainer c = new ModContainer(meta, null, null);
        c.setState(state);
        return c;
    }
}
