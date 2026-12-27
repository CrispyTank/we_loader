package net.neoforged.bus.api;

/**
 * 事件总线门面。对应 NeoForge {@code net.neoforged.bus.api.IEventBus}。
 *
 * <p>自研兼容实现：按事件类型注册监听并同类型派发；可取消事件（委托 WE 核心
 * {@code CancelableEvent} 语义）派发后回传是否被取消。未实现优先级、泛型超类型
 * 匹配等高级总线能力。</p>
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
     * @return 事件未被取消返回 {@code true}；可取消事件被订阅者标注取消返回 {@code false}
     */
    boolean post(Object event);
}
