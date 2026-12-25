package io.example.wel;

import io.weloader.api.annotation.Entrypoint;
import io.weloader.api.annotation.EventHandler;
import io.weloader.api.annotation.Mod;
import io.weloader.api.context.ModContext;
import io.weloader.api.event.RegistryEvent;

/**
 * WE Loader 原生示例模组。
 * 注解独立描述模组，we.mod.json 提供同源元数据与入口类声明。
 */
@Mod(id = "we-native-example", name = "WE 原生示例模组", version = "1.0.0", authors = "WE Loader Team")
public class NativeMod {

    /**
     * 初始化入口：绑定到 INIT 阶段。
     *
     * @param ctx 模组上下文
     */
    @Entrypoint
    public void onInit(ModContext ctx) {
        ctx.getLogger().info("原生示例模组入口被调用: " + ctx.getModId());
        ctx.getBus().post(new RegistryEvent());
    }

    /**
     * 注册表事件订阅占位方法。
     *
     * @param event 注册表事件
     */
    @EventHandler
    public void onRegistry(RegistryEvent event) {
        // 演示事件订阅：注册内容可在此写入 ctx.getRegistry()
    }
}
