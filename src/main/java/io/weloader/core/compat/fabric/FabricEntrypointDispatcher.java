package io.weloader.core.compat.fabric;

import io.weloader.mod.ModContainer;
import io.weloader.mod.ModSide;
import io.weloader.util.Log;
import net.fabricmc.loader.api.entrypoint.ClientInitializer;
import net.fabricmc.loader.api.entrypoint.ServerInitializer;

/**
 * Fabric 侧入口点回调派发器：在 INIT 阶段按运行侧别把实例上的客户端/服务端
 * 门面接口回调派发到对应方法。
 *
 * <p>自研门面实现，不引用上游 fabric-loader 构件；单个入口回调抛错被隔离记录，
 * 不影响其余模组。</p>
 */
public final class FabricEntrypointDispatcher {

    private FabricEntrypointDispatcher() {
    }

    /**
     * 按侧别派发 Fabric 门面入口回调。
     *
     * @param container 模组容器
     */
    public static void dispatch(ModContainer container) {
        if (container == null || container.getInstance() == null) {
            return;
        }
        Object instance = container.getInstance();
        ModSide side = container.getMetadata().getSide();
        if (side == null) {
            side = ModSide.MAIN;
        }
        if (instance instanceof ClientInitializer client && side != ModSide.SERVER) {
            Log.info("Fabric 客户端入口门面回调派发: " + container.getMetadata().getId());
            safeInvoke(container, "onInitializeClient", client::onInitializeClient);
        }
        if (instance instanceof ServerInitializer server && side != ModSide.CLIENT) {
            Log.info("Fabric 服务端入口门面回调派发: " + container.getMetadata().getId());
            safeInvoke(container, "onInitializeServer", server::onInitializeServer);
        }
    }

    private static void safeInvoke(ModContainer container, String method, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            Log.error("Fabric 入口回调失败，已隔离: " + container.getMetadata().getId()
                    + "#" + method + "，原因: " + t.getMessage());
        }
    }
}
