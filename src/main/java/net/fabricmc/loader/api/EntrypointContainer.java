package net.fabricmc.loader.api;

/**
 * 入口点容器（上游 FQN）。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.entrypoint.EntrypointContainer}。
 *
 * @param <T> 入口点实例类型
 */
public interface EntrypointContainer<T> {

    /**
     * @return 入口点实例
     */
    T getEntrypoint();

    /**
     * @return 所属模组容器门面（上游方法名 {@code getProvider}）
     */
    ModContainer getProvider();

    /**
     * @return 入口定义（上游原始 entrypoint 声明串）；无则返回空串
     */
    String getDefinition();
}
