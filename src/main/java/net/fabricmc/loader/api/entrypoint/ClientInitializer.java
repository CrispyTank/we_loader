package net.fabricmc.loader.api.entrypoint;

/**
 * 客户端侧入口点。对应 Fabric Loader API {@code ...entrypoint.ClientInitializer}。
 *
 * <p>实现类被兼容层实例化后，在客户端侧（MAIN/CLIENT）初始化阶段回调
 * {@link #onInitializeClient()}。当前为自研门面，未打包上游 fabric-loader 构件。</p>
 */
public interface ClientInitializer {

    /**
     * 客户端初始化回调。
     */
    void onInitializeClient();
}
