package io.example.fab;

import io.weloader.api.context.ModContext;

/**
 * Fabric 格式示例模组。
 * 兼容层反射识别约定方法 {@code onInitialize}，在 INIT 阶段调用。
 */
public class FabricMod {

    /**
     * Fabric 约定初始化方法（兼容层映射到 WE 生命周期 INIT 阶段）。
     *
     * @param ctx 模组上下文（兼容层反射注入，允许缺省参数）
     */
    public void onInitialize(ModContext ctx) {
        ctx.getLogger().info("Fabric 示例模组 main 入口被调用: " + ctx.getModId());
    }
}
