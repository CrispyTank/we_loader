package net.neoforged.bus.api;

/**
 * NeoForge 事件基类门面。对应上游 {@code net.neoforged.bus.api.Event}。
 *
 * <p>自研兼容实现：事件标记基类，不携带 MC 运行时对象。可取消事件实现
 * {@link ICancellableEvent}。真实事件派发绑定 MC 世界/实体/客户端回调，
 * BLOCKED-on-real-MC（无头环境未验证）。基类成员以上游 EventBus 源码为准，部分为待复核占位。</p>
 */
public abstract class Event {
    /** 构造事件基类。 */
    protected Event() {
    }
}
