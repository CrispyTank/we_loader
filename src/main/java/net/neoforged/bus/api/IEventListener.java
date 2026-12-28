package net.neoforged.bus.api;

/**
 * @deprecated 旧版事件监听函数接口，仅作为加载器内部兼容适配器保留，不对模组承诺。
 * 新代码应使用 {@link EventListener} 或 {@code java.util.function.Consumer} 回调。
 *
 * @param <T> 事件类型
 */
@Deprecated
public interface IEventListener<T> {

    /**
     * 事件回调。
     *
     * @param event 事件实例
     */
    void invoke(T event);
}
