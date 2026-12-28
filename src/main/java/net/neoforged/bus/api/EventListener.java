package net.neoforged.bus.api;

/**
 * 事件监听包装基类门面。对应上游 {@code net.neoforged.bus.api.EventListener}（bus 8.0.5）。
 *
 * <p>上游为 {@code sealed} 类，许可内部 Consumer/Generated/Subscribe 三类实现；本门面仅暴露
 * 抽象基类与 {@link #invoke(Event)} 契约，密封许可清单与 ASM 生成包装器待真实链路落地
 * （BLOCKED-on-real-MC）。</p>
 */
public abstract class EventListener {

    /**
     * 派发事件到本监听。
     *
     * @param event 事件实例
     */
    public abstract void invoke(Event event);
}
