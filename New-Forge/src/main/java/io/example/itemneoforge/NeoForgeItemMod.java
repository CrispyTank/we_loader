package io.example.itemneoforge;

import io.weloader.api.annotation.Mod;
import io.weloader.api.context.ModContext;

/**
 * NeoForge（New Forge）格式示例模组：在加载时注册一个名为“示例”的物品。
 *
 * <p>兼容层识别 toml 声明的主类与初始化约定方法，映射到 WE 生命周期 INIT 阶段。
 * 物品无材质、无效果，仅演示 NeoForge 格式入口与注册表用法。</p>
 */
@Mod(id = "neoforge-item-example", name = "示例物品模组（New Forge 格式）",
        version = "1.0.0", authors = "WE Loader Team")
public class NeoForgeItemMod {

    /**
     * 主类初始化方法（兼容层约定方法映射到 INIT 阶段）。
     *
     * @param ctx 模组上下文
     */
    public void onInit(ModContext ctx) {
        ExampleItem item = new ExampleItem("neoforge_item_example", "示例");
        ctx.getRegistry().register(item.id(), item);
        ctx.getLogger().info("已注册物品: " + item.displayName() + "（无材质、无效果）");
    }
}
