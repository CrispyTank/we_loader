package io.weloader.api.registry;

/**
 * 实体类型描述符。类别固定为 {@link ContentCategory#ENTITY_TYPE}。
 */
public class EntityTypeDescriptor extends ContentDescriptor {

    /**
     * @param id          命名空间 id（形如 {@code namespace:path}）
     * @param displayName 显示名
     * @param description 描述（可为空）
     */
    public EntityTypeDescriptor(String id, String displayName, String description) {
        super(ContentCategory.ENTITY_TYPE, id, displayName, description);
    }
}
