package io.weloader.test;

import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.fabric.FabricModContainer;
import io.weloader.mod.ModContainer;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSource;
import io.weloader.mod.ModState;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Optional;

/**
 * Fabric Loader 门面 0.16.14 对齐离线断言。
 *
 * <p>合成夹具：通过 {@link CompatRegistry#register} 登记一个内部 {@link ModContainer}
 * （合成 {@link ModMetadata} + 空 classloader + 临时 Path），不加载真实 MC 类、不联网。
 * 覆盖：门面单例同一性、按 id 命中/未命中正反例、容器/元数据委托一致性、对象表与映射解析器
 * 安全默认值。夹具结束后 {@link CompatRegistry#clear()} 复位，避免污染同 JVM 其他 harness。</p>
 *
 * <p>本 harness 只验证门面委托层；嵌套父模组链路、真实映射解析属 C5 已知缺口，不在本轮冒充已验。</p>
 */
public final class FabricFacadeParityChecks {

    private FabricFacadeParityChecks() {
    }

    private static final String FIXTURE_ID = "parity-fixture";
    private static final String FIXTURE_NAME = "Parity Fixture";
    private static final String FIXTURE_VERSION = "1.2.3";
    private static final String UNKNOWN_ID = "no-such-mod-parity";

    public static void run() throws Exception {
        Path tempDir = Files.createTempDirectory("we-fabric-parity");
        ModMetadata internalMeta = new ModMetadata.Builder()
                .source(ModSource.WE)
                .id(FIXTURE_ID)
                .name(FIXTURE_NAME)
                .version(FIXTURE_VERSION)
                .authors("Alice")
                .description("合成夹具模组")
                .build();
        ModContainer internalContainer = new ModContainer(internalMeta, null, tempDir);
        // 门面只命中成功状态（LOADED/INITIALIZED）容器；夹具置 LOADED 以对齐既有命中断言。
        internalContainer.setState(ModState.LOADED);

        try {
            CompatRegistry.register(internalContainer);
            checkFacadeDelegation(internalContainer);
        } finally {
            CompatRegistry.clear();
        }
    }

    private static void checkFacadeDelegation(ModContainer internalContainer) {
        // 1. 门面单例：非空且两次取得为同一实例
        FabricLoader first = FabricLoader.getInstance();
        FabricLoader second = FabricLoader.getInstance();
        TestSuite.recordCheck(first != null, "FabricLoader.getInstance() 非空");
        TestSuite.recordCheck(first == second, "FabricLoader.getInstance() 两次返回同一适配器实例");

        // 2. getAllMods 包含已登记容器（按内部委托身份比对）
        Collection<net.fabricmc.loader.api.ModContainer> all = first.getAllMods();
        TestSuite.recordCheck(all != null && !all.isEmpty(), "getAllMods() 非空且包含已登记夹具");
        boolean found = false;
        for (net.fabricmc.loader.api.ModContainer facade : all) {
            if (facade instanceof FabricModContainer fm && fm.getDelegate() == internalContainer) {
                found = true;
                break;
            }
        }
        TestSuite.recordCheck(found, "getAllMods() 条目委托回内部夹具容器");

        // 3. 正向：按 id 命中，门面元数据与内部元数据一致
        Optional<net.fabricmc.loader.api.ModContainer> hit = first.getModContainer(FIXTURE_ID);
        TestSuite.recordCheck(hit.isPresent(), "getModContainer(已知 id) 命中");
        TestSuite.recordCheck(first.isModLoaded(FIXTURE_ID), "isModLoaded(已知 id) 为 true");
        if (hit.isPresent()) {
            net.fabricmc.loader.api.metadata.ModMetadata facadeMeta = hit.get().getMetadata();
            TestSuite.recordCheck(FIXTURE_ID.equals(facadeMeta.getId()),
                    "门面 metadata id 与内部一致: " + facadeMeta.getId());
            TestSuite.recordCheck(FIXTURE_NAME.equals(facadeMeta.getName()),
                    "门面 metadata name 与内部一致: " + facadeMeta.getName());
            TestSuite.recordCheck(FIXTURE_VERSION.equals(facadeMeta.getVersion().getFriendlyString()),
                    "门面 metadata version 与内部一致: " + facadeMeta.getVersion().getFriendlyString());
            TestSuite.recordCheck(hit.get() instanceof FabricModContainer fm
                            && fm.getDelegate() == internalContainer,
                    "门面容器委托回内部容器实例");
        }

        // 4. 反向：未知 id 为空、未加载
        TestSuite.recordCheck(first.getModContainer(UNKNOWN_ID).isEmpty(),
                "getModContainer(未知 id) 为空");
        TestSuite.recordCheck(!first.isModLoaded(UNKNOWN_ID), "isModLoaded(未知 id) 为 false");

        // 5. 共享对象表与映射解析器安全默认值
        TestSuite.recordCheck(first.getObjectShare() != null, "getObjectShare() 非空");
        TestSuite.recordCheck(first.getMappingResolver() != null, "getMappingResolver() 非空（安全占位）");
        TestSuite.recordCheck(first.getEnvironmentType() == EnvType.CLIENT,
                "getEnvironmentType() 安全默认 CLIENT");
        TestSuite.recordCheck(!first.isDevelopmentEnvironment(), "isDevelopmentEnvironment() 安全默认 false");
        TestSuite.recordCheck(first.getLaunchArguments(false) != null, "getLaunchArguments(false) 非 null 数组");

        // 6. 游戏目录 / 配置目录门面不得返回 null（模组会直接 resolve 子路径，null 会 NPE）
        Path gameDir = first.getGameDir();
        Path configDir = first.getConfigDir();
        TestSuite.recordCheck(gameDir != null, "getGameDir() 非空（未登记时回落 user.dir 绝对路径）");
        TestSuite.recordCheck(configDir != null, "getConfigDir() 非空（未登记时回落 gameDir/config）");
        TestSuite.recordCheck(gameDir != null && configDir != null
                && configDir.equals(gameDir.resolve("config")), "getConfigDir() 位于游戏目录 config 子路径");
    }
}
