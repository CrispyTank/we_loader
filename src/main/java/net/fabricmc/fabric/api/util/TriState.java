package net.fabricmc.fabric.api.util;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * 三态布尔门面。对应上游 {@code net.fabricmc.fabric.api.util.TriState}：
 * 表示 true / false / 缺省回落三态。纯数据模型，可无头自测。
 */
public enum TriState {
    /** 布尔 false。 */
    FALSE,
    /** 引用缺省值，通常作为回落。 */
    DEFAULT,
    /** 布尔 true。 */
    TRUE;

    /**
     * 由布尔值取得三态。
     *
     * @param bool 布尔值
     * @return {@link #TRUE} 或 {@link #FALSE}
     */
    public static TriState of(boolean bool) {
        return bool ? TRUE : FALSE;
    }

    /**
     * 由可空装箱布尔取得三态；{@code null} 返回 {@link #DEFAULT}。
     *
     * @param bool 可空布尔
     * @return 对应三态
     */
    public static TriState of(Boolean bool) {
        return bool == null ? DEFAULT : of(bool.booleanValue());
    }

    /**
     * @return {@link #TRUE} 为 true，否则 false
     */
    public boolean get() {
        return this == TRUE;
    }

    /**
     * @return {@link #DEFAULT} 返回 {@code null}；否则 true/false
     */
    public Boolean getBoxed() {
        return this == DEFAULT ? null : this.get();
    }

    /**
     * 缺省时回落到给定值。
     *
     * @param value 回落布尔值
     * @return 三态值或回落值
     */
    public boolean orElse(boolean value) {
        return this == DEFAULT ? value : this.get();
    }

    /**
     * 缺省时由供应商取得回落值。
     *
     * @param supplier 回落供应商
     * @return 三态值或回落值
     */
    public boolean orElseGet(BooleanSupplier supplier) {
        return this == DEFAULT ? supplier.getAsBoolean() : this.get();
    }

    /**
     * 非缺省时映射布尔值。
     *
     * @param mapper 映射函数
     * @param <T>    结果类型
     * @return 映射结果；缺省或映射为 null 时返回空 Optional
     */
    public <T> Optional<T> map(BooleanFunction<? extends T> mapper) {
        Objects.requireNonNull(mapper, "Mapper function cannot be null");
        if (this == DEFAULT) {
            return Optional.empty();
        }
        return Optional.ofNullable(mapper.apply(this.get()));
    }

    /**
     * 缺省时抛出供应商产生的异常。
     *
     * @param exceptionSupplier 异常供应商
     * @param <X>                异常类型
     * @return 三态布尔值
     * @throws X 若为 {@link #DEFAULT}
     */
    public <X extends Throwable> boolean orElseThrow(Supplier<X> exceptionSupplier) throws X {
        if (this != DEFAULT) {
            return this.get();
        }
        throw exceptionSupplier.get();
    }
}
