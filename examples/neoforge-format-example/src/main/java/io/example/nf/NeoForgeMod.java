package io.example.nf;

import io.weloader.api.annotation.Mod;
import io.weloader.api.context.ModContext;

/**
 * NeoForge 格式示例模组。
 * toml 声明入口类，兼容层识别初始化约定方法并映射到 INIT 阶段。
 */
@Mod(id = "neoforge-format-example", name = "NeoForge 格式示例模组", version = "1.0.0", authors = "WE Loader Team")
public class NeoForgeMod {

    /**
     * 主类初始化方法（兼容层约定方法映射到 INIT 阶段）。
     *
     * @param ctx 模组上下文
     */
    public void onInit(ModContext ctx) {
        ctx.getLogger().info("NeoForge 示例模组主类初始化方法被调用: " + ctx.getModId());
    }
}
