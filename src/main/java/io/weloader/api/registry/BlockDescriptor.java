package io.weloader.api.registry;

/**
 * 方块描述符。类别固定为 {@link ContentCategory#BLOCK}。
 */
public class BlockDescriptor extends ContentDescriptor {

    /**
     * @param id          命名空间 id（形如 {@code namespace:path}）
     * @param displayName 显示名
     * @param description 描述（可为空）
     */
    public BlockDescriptor(String id, String displayName, String description) {
        super(ContentCategory.BLOCK, id, displayName, description);
    }
}
