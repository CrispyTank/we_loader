package net.fabricmc.loader.api;

/**
 * 入口点容器兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.ModEntrypointContainer}。
 *
 * @param <T> 入口点实例类型
 */
public interface ModEntrypointContainer<T> {

    /**
     * @return 入口点实例
     */
    T getEntrypoint();

    /**
     * @return 所属模组容器门面
     */
    ModContainer getModContainer();
}
