package net.fabricmc.fabric.api.util;

/**
 * 布尔入参函数接口门面。对应上游 {@code net.fabricmc.fabric.api.util.BooleanFunction}。
 *
 * @param <R> 返回类型
 */
@FunctionalInterface
public interface BooleanFunction<R> {
    /**
     * 应用函数。
     *
     * @param value 布尔入参
     * @return 结果
     */
    R apply(boolean value);
}
