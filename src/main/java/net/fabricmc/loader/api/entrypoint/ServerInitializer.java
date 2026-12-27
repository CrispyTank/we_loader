package net.fabricmc.loader.api.entrypoint;

/**
 * 服务端侧入口点。对应 Fabric Loader API {@code ...entrypoint.ServerInitializer}。
 *
 * <p>实现类被兼容层实例化后，在服务端侧（MAIN/SERVER）初始化阶段回调
 * {@link #onInitializeServer()}。当前为自研门面，未打包上游 fabric-loader 构件。</p>
 */
public interface ServerInitializer {

    /**
     * 服务端初始化回调。
     */
    void onInitializeServer();
}
