package net.neoforged.bus.api;

/**
 * 事件总线门面。对应 NeoForge {@code net.neoforged.bus.api.IEventBus}。
 *
 * <p>自研兼容实现：按事件类型注册监听并按类型（含子类/超类型匹配）派发；可取消事件
 * 派发后回传是否被取消。优先级排序、{@code @SubscribeEvent} 方法扫描在本层实现；
 * 过滤器重载签名以上游 EventBus 源码为准，部分为待复核占位。</p>
 */
public interface IEventBus {

    /**
     * 注册指定事件类型的监听（默认优先级 NORMAL）。
     *
     * @param type      事件类型
     * @param listener  监听函数
     * @param <T>       事件类型
     */
    <T> void addListener(Class<T> type, IEventListener<T> listener);

    /**
     * 注册指定事件类型与优先级的监听。
     *
     * @param type      事件类型
     * @param priority  派发优先级
     * @param listener  监听函数
     * @param <T>       事件类型
     */
    <T> void addListener(Class<T> type, EventPriority priority, IEventListener<T> listener);

    /**
     * 过滤器重载（待复核）：保留签名位，过滤器当前不参与过滤判定。
     *
     * @param type      事件类型
     * @param priority  派发优先级
     * @param listener  监听函数
     * @param filters   过滤器数组（占位）
     * @param <T>       事件类型
     */
    @SuppressWarnings("unchecked")
    <T> void addListener(Class<T> type, EventPriority priority, IEventListener<T> listener,
                         IFilter<T>... filters);

    /**
     * 扫描订阅者对象上标注 {@link SubscribeEvent} 的方法并登记。
     *
     * @param subscriber 订阅者实例
     */
    void addListener(Object subscriber);

    /**
     * 派发事件到匹配监听。
     *
     * @param event 事件实例
     * @return 事件未被取消返回 {@code true}；可取消事件被订阅者标注取消返回 {@code false}
     *
     * <p>注：上游 20.2+ {@code post} 返回事件本身；本门面保留旧版 boolean 语义
     * （BLOCKERS 已标注，待与 EventBus 源码复核后对齐）。</p>
     */
    boolean post(Object event);
}
