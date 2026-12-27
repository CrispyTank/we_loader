package net.fabricmc.loader.api;

import io.weloader.core.compat.CompatRegistry;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Fabric Loader 兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.FabricLoader}。
 *
 * <p>自研兼容实现（非 Fabric Loader 分发）：容器与元数据由加载器内部 {@link CompatRegistry}
 * 支撑；未实现的能力（mod 发现回调、入口点类型反射解析、依赖查询等）在调用时返回空集合/
 * 安全默认值，不在模组主线程抛异常。</p>
 */
public final class FabricLoader {

    private static final FabricLoader INSTANCE = new FabricLoader();

    private FabricLoader() {
    }

    /**
     * @return 加载器门面单例
     */
    public static FabricLoader getInstance() {
        return INSTANCE;
    }

    /**
     * 按 id 查询模组容器。
     *
     * @param modId 模组 id
     * @return 容器门面，不存在返回空
     */
    public Optional<ModContainer> getModContainer(String modId) {
        return CompatRegistry.byId(modId).map(io.weloader.core.compat.fabric.FabricModContainer::new);
    }

    /**
     * @return 全部已加载模组容器门面
     */
    public List<ModContainer> getAllMods() {
        List<ModContainer> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            result.add(new io.weloader.core.compat.fabric.FabricModContainer(c));
        }
        return result;
    }

    /**
     * @param modId 模组 id
     * @return 模组是否已加载
     */
    public boolean isModLoaded(String modId) {
        return CompatRegistry.isLoaded(modId);
    }

    /**
     * 按入口点类型返回入口点容器。当前兼容层每个模组仅有一个主入口实例，
     * 不按 Fabric 的 entrypoint 类型（main/client/server）二次区分。
     *
     * @param entrypointType 入口点类型标识（保留参数，当前不参与过滤）
     * @param type           入口点实例类型
     * @param <T>            入口点类型
     * @return 入口点容器列表
     */
    @SuppressWarnings("unchecked")
    public <T> List<ModEntrypointContainer<T>> getEntrypointContainers(String entrypointType, Class<T> type) {
        List<ModEntrypointContainer<T>> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            Object instance = c.getInstance();
            if (instance != null && type.isInstance(instance)) {
                ModContainer facade = new io.weloader.core.compat.fabric.FabricModContainer(c);
                result.add(new io.weloader.core.compat.fabric.FabricEntrypointContainer<>(facade, (T) instance));
            }
        }
        return result;
    }

    /**
     * @return 运行环境类型；当前无头/离线链路按生产环境返回
     */
    public EnvironmentType getEnvironmentType() {
        return EnvironmentType.PRODUCTION;
    }

    /**
     * @return 游戏目录，未设置返回 null
     */
    public Path getGameDir() {
        return CompatRegistry.gameDir();
    }

    /**
     * @return 配置目录，未设置返回 null
     */
    public Path getConfigDir() {
        return CompatRegistry.configDir();
    }
}
