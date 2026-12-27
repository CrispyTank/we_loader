package net.neoforged.neoforge.registries;

import java.util.function.Supplier;

/**
 * 物品专用注册句柄壳。对应上游 {@code DeferredItem}。
 *
 * <p>B1 纯壳：类型参数未绑定真实 MC {@code Item} 类型（B2，BLOCKED-on-real-MC）。</p>
 *
 * @param <T> 物品类型占位
 */
public final class DeferredItem<T> extends DeferredHolder<T, T> {

    private DeferredItem(ResourceLocation id, Supplier<? extends T> supplier) {
        super(id, supplier);
    }

    /**
     * 构造物品句柄壳。
     *
     * @param id       注册 id
     * @param supplier 物品供应商
     * @param <T>      物品类型占位
     * @return 物品句柄
     */
    public static <T> DeferredItem<T> create(ResourceLocation id, Supplier<? extends T> supplier) {
        return new DeferredItem<>(id, supplier);
    }
}
