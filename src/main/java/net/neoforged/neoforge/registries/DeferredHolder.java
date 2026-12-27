package net.neoforged.neoforge.registries;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * 注册持有句柄壳。对应上游 {@code DeferredHolder}。
 *
 * <p>B1 纯注册位：持有注册 id 与供应商；未绑定真实 MC 注册表时 {@link #value()} 抛出
 * 隔离异常，{@link #isBound()} 返回 false。真实句柄解析依赖 MC Registry（B2，
 * BLOCKED-on-real-MC 无头环境未验证）。</p>
 *
 * @param <T> 注册值类型
 * @param <R> 具体句柄值类型
 */
public class DeferredHolder<T, R extends T> implements Supplier<R> {

    private final ResourceLocation id;
    private final Supplier<? extends R> supplier;
    private boolean bound;

    /**
     * @param id       注册 id
     * @param supplier 值供应商（可为 null）
     */
    protected DeferredHolder(ResourceLocation id, Supplier<? extends R> supplier) {
        this.id = id;
        this.supplier = supplier;
        this.bound = false;
    }

    /**
     * 构造未绑定句柄。
     *
     * @param id 注册 id
     * @param <T> 值类型
     * @param <R> 句柄类型
     * @return 未绑定句柄
     */
    public static <T, R extends T> DeferredHolder<T, R> create(ResourceLocation id) {
        return new DeferredHolder<>(id, null);
    }

    /**
     * @return 注册 id
     */
    public ResourceLocation getId() {
        return id;
    }

    /**
     * @return 是否已绑定真实注册表（B1 壳内恒 false）
     */
    public boolean isBound() {
        return bound;
    }

    /**
     * 绑定句柄（加载器内部接线位，B2 使用）。
     *
     * @param bound 绑定状态
     */
    public void markBound(boolean bound) {
        this.bound = bound;
    }

    /**
     * @return 句柄值；未绑定抛 {@link IllegalStateException}（隔离异常，B2 接缝）
     */
    public R value() {
        if (!bound) {
            throw new IllegalStateException("DeferredHolder 尚未绑定 MC 注册表: " + id
                    + "（BLOCKED-on-real-MC）");
        }
        return get();
    }

    @Override
    public R get() {
        return supplier == null ? null : supplier.get();
    }

    /**
     * @return 句柄值可选视图；未绑定返回空
     */
    public Optional<R> asOptional() {
        R value = get();
        return Optional.ofNullable(value);
    }

    @Override
    public String toString() {
        return "DeferredHolder{" + id + ", bound=" + bound + "}";
    }
}
