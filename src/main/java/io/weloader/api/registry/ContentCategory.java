package io.weloader.api.registry;

/**
 * 内容类别：自建模型内对模组可注册内容的分类。
 *
 * <p>当前仅作为描述符归类键，尚未映射到 MC 物品/方块/实体类型（待世界挂接）。</p>
 */
public enum ContentCategory {

    /** 物品。 */
    ITEM,

    /** 方块。 */
    BLOCK,

    /** 实体类型。 */
    ENTITY_TYPE,

    /** 配方。 */
    RECIPE,

    /** 标签（物品/方块标签等）。 */
    TAG,

    /** 其他自定义内容。 */
    OTHER
}
