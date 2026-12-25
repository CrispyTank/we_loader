package io.example.itemwe;

import io.weloader.api.annotation.Entrypoint;
import io.weloader.api.annotation.Mod;
import io.weloader.api.context.ModContext;

/**
 * WE 原生格式示例模组：在加载时注册一个名为“示例”的物品。
 *
 * <p>物品无材质、无效果，仅演示 WE 原生格式的入口与注册表用法。</p>
 */
@Mod(id = "we-item-example", name = "示例物品模组", version = "1.0.0", authors = "WE Loader Team")
public class WeItemMod {

    /**
     * INIT 阶段入口：注册示例物品。
     *
     * @param ctx 模组上下文
     */
    @Entrypoint
    public void onInit(ModContext ctx) {
        ExampleItem item = new ExampleItem("we_item_example", "示例");
        ctx.getRegistry().register(item.id(), item);
        ctx.getLogger().info("已注册物品: " + item.displayName() + "（无材质、无效果）");
    }
}
