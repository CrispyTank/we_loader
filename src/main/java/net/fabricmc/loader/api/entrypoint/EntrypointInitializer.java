package net.fabricmc.loader.api.entrypoint;

/**
 * 通用入口点（Fabric {@code EntrypointInitializer} 兼容别名）。
 *
 * <p>对应 Fabric Loader API {@code net.fabricmc.loader.api.entrypoint.EntrypointInitializer}。</p>
 */
public interface EntrypointInitializer {

    /**
     * 模组初始化回调。
     */
    void onInitialize();
}
