package io.example.itemfabric;

import io.weloader.api.context.ModContext;

/**
 * Fabric 格式示例模组：在加载时注册一个名为“示例”的物品。
 *
 * <p>兼容层识别 Fabric 约定方法 {@code onInitialize}，映射到 WE 生命周期 INIT 阶段。
 * 物品无材质、无效果，仅演示 Fabric 格式入口与注册表用法。</p>
 */
public class FabricItemMod {

    /**
     * Fabric 约定初始化入口。
     *
     * @param ctx 模组上下文（兼容层反射注入，允许缺省参数）
     */
    public void onInitialize(ModContext ctx) {
        ExampleItem item = new ExampleItem("fabric_item_example", "示例");
        ctx.getRegistry().register(item.id(), item);
        ctx.getLogger().info("已注册物品: " + item.displayName() + "（无材质、无效果）");
    }
}
