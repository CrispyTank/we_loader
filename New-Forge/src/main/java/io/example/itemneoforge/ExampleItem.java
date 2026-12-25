package io.example.itemneoforge;

/**
 * 示例物品描述符。
 *
 * <p>演示用：物品名为“示例”，不提供材质模型，也不携带任何特殊效果。
 * 在真实 Minecraft 挂接中，此类描述符会映射到加载器的物品注册扩展点。</p>
 *
 * @param id          物品注册 id
 * @param displayName 物品显示名（示例）
 * @param hasTexture  是否有材质（示例为 false）
 * @param hasEffect   是否有特殊效果（示例为 false）
 */
public record ExampleItem(String id, String displayName, boolean hasTexture, boolean hasEffect) {

    /**
     * 便捷构造：无材质、无效果。
     *
     * @param id          物品注册 id
     * @param displayName 物品显示名
     */
    public ExampleItem(String id, String displayName) {
        this(id, displayName, false, false);
    }
}
