package net.fabricmc.api;

/**
 * 客户端侧入口点（上游经典 FQN）。对应 Fabric Loader API
 * {@code net.fabricmc.api.ClientModInitializer}。
 *
 * <p>上游 key 为 {@code client}；实现类在客户端侧（MAIN/CLIENT）初始化阶段回调
 * {@link #onInitializeClient()}。</p>
 */
@FunctionalInterface
public interface ClientModInitializer {

    /**
     * 客户端初始化回调。
     */
    void onInitializeClient();
}
