package net.neoforged.neoforge.capabilities;

import net.neoforged.neoforge.registries.ResourceLocation;

/**
 * 物品能力类型标识壳。对应上游 {@code ItemCapability}。B1 纯对象壳。
 *
 * @param <C> 上下文类型占位
 * @param <T> 能力类型占位
 */
public final class ItemCapability<C, T> {

    private final ResourceLocation id;

    private ItemCapability(ResourceLocation id) {
        this.id = id;
    }

    /**
     * @param id 能力 id
     * @param <C> 上下文类型占位
     * @param <T> 能力类型占位
     * @return 能力标识
     */
    public static <C, T> ItemCapability<C, T> create(ResourceLocation id) {
        return new ItemCapability<>(id);
    }

    /**
     * @return 能力 id
     */
    public ResourceLocation getId() {
        return id;
    }
}
