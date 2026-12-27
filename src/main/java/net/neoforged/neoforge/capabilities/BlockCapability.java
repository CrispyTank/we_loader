package net.neoforged.neoforge.capabilities;

import net.neoforged.neoforge.registries.ResourceLocation;

/**
 * 方块能力类型标识壳。对应上游 {@code BlockCapability}。
 *
 * <p>B1 纯对象壳：持有能力 id；真实能力注册与查询为 B2。</p>
 *
 * @param <C> 上下文类型占位
 * @param <T> 能力类型占位
 */
public final class BlockCapability<C, T> {

    private final ResourceLocation id;

    private BlockCapability(ResourceLocation id) {
        this.id = id;
    }

    /**
     * 创建能力类型标识。
     *
     * @param id 能力 id
     * @param <C> 上下文类型占位
     * @param <T> 能力类型占位
     * @return 能力标识
     */
    public static <C, T> BlockCapability<C, T> create(ResourceLocation id) {
        return new BlockCapability<>(id);
    }

    /**
     * @return 能力 id
     */
    public ResourceLocation getId() {
        return id;
    }
}
