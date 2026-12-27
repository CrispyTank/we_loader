package io.weloader.api.registry;

/**
 * 物品描述符。类别固定为 {@link ContentCategory#ITEM}。
 */
public class ItemDescriptor extends ContentDescriptor {

    /**
     * @param id          命名空间 id（形如 {@code namespace:path}）
     * @param displayName 显示名
     * @param description 描述（可为空）
     */
    public ItemDescriptor(String id, String displayName, String description) {
        super(ContentCategory.ITEM, id, displayName, description);
    }
}
