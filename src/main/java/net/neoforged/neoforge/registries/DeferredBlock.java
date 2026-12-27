package net.neoforged.neoforge.registries;

import java.util.function.Supplier;

/**
 * 方块专用注册句柄壳。对应上游 {@code DeferredBlock}。
 *
 * <p>B1 纯壳：类型参数未绑定真实 MC {@code Block} 类型（B2，BLOCKED-on-real-MC）。</p>
 *
 * @param <T> 方块类型占位
 */
public final class DeferredBlock<T> extends DeferredHolder<T, T> {

    private DeferredBlock(ResourceLocation id, Supplier<? extends T> supplier) {
        super(id, supplier);
    }

    /**
     * 构造方块句柄壳。
     *
     * @param id       注册 id
     * @param supplier 方块供应商
     * @param <T>      方块类型占位
     * @return 方块句柄
     */
    public static <T> DeferredBlock<T> create(ResourceLocation id, Supplier<? extends T> supplier) {
        return new DeferredBlock<>(id, supplier);
    }
}
