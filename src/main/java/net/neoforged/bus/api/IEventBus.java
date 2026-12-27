package net.neoforged.bus.api;

/**
 * 事件总线门面。对应 NeoForge {@code net.neoforged.bus.api.IEventBus}。
 *
 * <p>自研兼容实现：仅支持按事件类型注册监听与同类型派发；
 * 未实现优先级、取消事件、泛型超类型匹配等高级总线能力。</p>
 */
public interface IEventBus {

    /**
     * 注册指定事件类型的监听。
     *
     * @param type      事件类型
     * @param listener  监听函数
     * @param <T>       事件类型
     */
    <T> void addListener(Class<T> type, IEventListener<T> listener);

    /**
     * 派发事件到匹配监听。
     *
     * @param event 事件实例
     */
    void post(Object event);
}
