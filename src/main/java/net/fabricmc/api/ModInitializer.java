package net.fabricmc.api;

/**
 * 模组主入口点（上游经典 FQN）。对应 Fabric Loader API
 * {@code net.fabricmc.api.ModInitializer}。
 *
 * <p>实现类被兼容层实例化后，在 INIT 阶段回调 {@link #onInitialize()}。
 * 上游 key 为 {@code main}。</p>
 */
@FunctionalInterface
public interface ModInitializer {

    /**
     * 模组初始化回调。
     */
    void onInitialize();
}
