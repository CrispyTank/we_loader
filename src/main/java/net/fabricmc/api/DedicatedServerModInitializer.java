package net.fabricmc.api;

/**
 * 专用服务端侧入口点（上游经典 FQN）。对应 Fabric Loader API
 * {@code net.fabricmc.api.DedicatedServerModInitializer}。
 *
 * <p>上游 key 为 {@code server}；实现类在服务端侧（MAIN/SERVER）初始化阶段回调
 * {@link #onInitializeServer()}。</p>
 */
@FunctionalInterface
public interface DedicatedServerModInitializer {

    /**
     * 专用服务端初始化回调。
     */
    void onInitializeServer();
}
