package net.fabricmc.loader.api.entrypoint;

/**
 * 模组主入口点。对应 Fabric Loader API {@code net.fabricmc.loader.api.entrypoint.ModInitializer}。
 *
 * <p>实现类被兼容层实例化后，在 INIT 阶段回调 {@link #onInitialize()}。</p>
 */
public interface ModInitializer {

    /**
     * 模组初始化回调。
     */
    void onInitialize();
}
