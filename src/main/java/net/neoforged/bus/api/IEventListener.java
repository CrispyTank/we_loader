package net.neoforged.bus.api;

/**
 * 事件监听函数接口。对应 NeoForge 总线 {@code net.neoforged.bus.api.IEventListener}。
 *
 * @param <T> 事件类型
 */
public interface IEventListener<T> {

    /**
     * 事件回调。
     *
     * @param event 事件实例
     */
    void invoke(T event);
}
