package net.fabricmc.loader.api;

import io.weloader.core.compat.CompatRegistry;
import net.fabricmc.api.EnvType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Fabric Loader 兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.FabricLoader}。
 *
 * <p>自研兼容实现（非 Fabric Loader 分发）：容器与元数据由加载器内部 {@link CompatRegistry}
 * 支撑；未实现的能力（mod 发现回调、映射解析等）在调用时返回空集合/安全默认值，
 * 不在模组主线程抛异常。</p>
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
    public Collection<ModContainer> getAllMods() {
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
     * 按 entrypoint key 取入口实例列表（不含容器）。
     *
     * @param key  entrypoint key（main/client/server/preLaunch 等）
     * @param type 入口实例类型
     * @param <T>  入口点类型
     * @return 匹配类型的入口实例列表
     */
    @SuppressWarnings("unchecked")
    public <T> List<T> getEntrypoints(String key, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (EntrypointContainer<T> container : getEntrypointContainers(key, type)) {
            result.add(container.getEntrypoint());
        }
        return result;
    }

    /**
     * 按入口点类型返回入口点容器。
     *
     * @param entrypointType 入口点类型标识（保留参数，当前不参与过滤）
     * @param type           入口点实例类型
     * @param <T>            入口点类型
     * @return 入口点容器列表
     */
    @SuppressWarnings("unchecked")
    public <T> List<EntrypointContainer<T>> getEntrypointContainers(String entrypointType, Class<T> type) {
        List<EntrypointContainer<T>> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            Object instance = c.getInstance();
            if (instance != null && type.isInstance(instance)) {
                ModContainer facade = new io.weloader.core.compat.fabric.FabricModContainer(c);
                String definition = c.getMetadata().getId();
                result.add(new io.weloader.core.compat.fabric.FabricEntrypointContainer<>(facade, (T) instance, definition));
            }
        }
        return result;
    }

    /**
     * 对每个入口实例执行回调；单实例异常被隔离记录，不中断其余入口。
     *
     * @param key      entrypoint key
     * @param type     入口实例类型
     * @param invoker  回调
     * @param <T>      入口点类型
     */
    public <T> void invokeEntrypoints(String key, Class<T> type, Consumer<? super T> invoker) {
        if (invoker == null) {
            return;
        }
        for (T entrypoint : getEntrypoints(key, type)) {
            try {
                invoker.accept(entrypoint);
            } catch (Throwable t) {
                io.weloader.util.Log.error("Fabric 入口回调失败，已隔离: " + t.getMessage());
            }
        }
    }

    /**
     * @return 全局跨模组共享对象表
     */
    public ObjectShare getObjectShare() {
        return CompatRegistry.objectShare();
    }

    /**
     * @return 是否开发环境；无头链路按生产环境返回 false
     */
    public boolean isDevelopmentEnvironment() {
        return false;
    }

    /**
     * @return 运行环境侧别；无头链路无真实环境感知时安全默认 CLIENT
     */
    public EnvType getEnvironmentType() {
        return EnvType.CLIENT;
    }

    /**
     * @param sanitize 是否抹除令牌等敏感信息（壳内保留参数，不做脱敏处理）
     * @return 启动参数数组；未记录返回空数组
     */
    public String[] getLaunchArguments(boolean sanitize) {
        return CompatRegistry.launchArguments();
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
