package net.neoforged.bus.api;

/**
 * 事件过滤器函数式接口。对应 NeoForge {@code net.neoforged.bus.api.IFilter}。
 *
 * <p>待复核：上游过滤器精确签名与组合方式未对照源码；本壳仅提供函数式接口占位，
 * {@code addListener} 过滤器重载当前在总线实现中保留参数位但不参与过滤判定。</p>
 *
 * @param <T> 事件类型
 */
@FunctionalInterface
public interface IFilter<T> {

    /**
     * @param event 事件实例
     * @return 是否放行
     */
    boolean test(T event);
}
