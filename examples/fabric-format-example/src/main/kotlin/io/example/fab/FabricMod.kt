package io.example.fab

import net.fabricmc.fabric.api.client.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.entrypoint.ModInitializer as FabricModInitializer
import net.fabricmc.loader.api.entrypoint.ClientInitializer
import net.fabricmc.loader.api.ModContainer
import net.fabricmc.loader.api.ModMetadata

/**
 * Fabric Language Kotlin 示例模组。
 *
 * 入口为 Kotlin `object` 单例（私有构造 + INSTANCE 静态字段），由 WE Loader 的
 * Kotlin 感知解析器取单例实例；内部调用自研 Fabric Loader / Fabric API 兼容门面，
 * 实现主侧 + 客户端侧入口回调，并在 READY 阶段收到客户端启动完成事件。
 */
object FabricMod : FabricModInitializer, ClientInitializer {

    override fun onInitialize() {
        val loader = FabricLoader.getInstance()
        val self: ModContainer = loader.getModContainer("fabric-format-example").orElseThrow()
        val meta: ModMetadata = self.metadata

        println("[fabric-kotlin] FabricLoader 取容器成功: id=${meta.id} " +
            "name=${meta.name} version=${meta.version.friendlyString} " +
            "authors=${meta.authors} depends=${meta.depends} " +
            "loaded=${loader.isModLoaded(meta.id)} env=${loader.environmentType}")

        ClientLifecycleEvents.CLIENT_STARTED.register(
            ClientLifecycleEvents.ClientStarted { onClientStarted() })
    }

    /** 客户端侧入口回调（ClientInitializer 门面，MAIN/CLIENT 侧派发）。 */
    override fun onInitializeClient() {
        println("[fabric-kotlin] onInitializeClient 客户端入口回调被触发")
    }

    /** 客户端启动完成回调（Fabric API 生命周期事件）。 */
    private fun onClientStarted() {
        println("[fabric-kotlin] CLIENT_STARTED 事件订阅被触发")
    }
}
