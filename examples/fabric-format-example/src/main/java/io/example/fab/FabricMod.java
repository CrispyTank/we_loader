package io.example.fab;

import net.fabricmc.fabric.api.client.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.ModMetadata;
import net.fabricmc.loader.api.entrypoint.ModInitializer;

import java.util.List;

/**
 * Fabric 格式示例模组。
 *
 * <p>真实调用 Fabric Loader 兼容门面：{@link FabricLoader} 取容器与元数据，
 * 并订阅 Fabric API 客户端启动完成事件；事件在 READY 阶段由加载器派发。</p>
 */
public class FabricMod implements ModInitializer {

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();

        ModContainer self = loader.getModContainer("fabric-format-example")
                .orElseThrow(() -> new IllegalStateException("自身容器未登记"));
        ModMetadata meta = self.getMetadata();
        List<String> authors = meta.getAuthors();

        System.out.println("[fabric] FabricLoader 取容器成功: id=" + meta.getId()
                + " name=" + meta.getName()
                + " version=" + meta.getVersion().getFriendlyString()
                + " authors=" + String.join(",", authors)
                + " loaded=" + loader.isModLoaded(meta.getId())
                + " env=" + loader.getEnvironmentType());

        ClientLifecycleEvents.CLIENT_STARTED.register(this::onClientStarted);
    }

    /**
     * 客户端启动完成回调（Fabric API 生命周期事件）。
     */
    private void onClientStarted() {
        System.out.println("[fabric] CLIENT_STARTED 事件订阅被触发");
    }
}
