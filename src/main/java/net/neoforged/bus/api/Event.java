package net.neoforged.bus.api;

/**
 * NeoForge 事件基类门面。对应上游 {@code net.neoforged.bus.api.Event}（bus 8.0.5）。
 *
 * <p>自研兼容实现：事件标记基类，不携带 MC 运行时对象。可取消事件实现
 * {@link ICancellableEvent}，取消标志由本类包私有字段承载。真实事件派发绑定 MC
 * 世界/实体/客户端回调，BLOCKED-on-real-MC（无头环境未验证）。</p>
 */
public abstract class Event {

    /** 取消标志，包私有，经 {@link ICancellableEvent} 默认方法读写。 */
    boolean isCanceled = false;

    /** 构造事件基类。 */
    protected Event() {
    }
}
