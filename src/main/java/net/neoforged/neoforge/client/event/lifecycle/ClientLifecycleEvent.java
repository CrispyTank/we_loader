package net.neoforged.neoforge.client.event.lifecycle;

import net.neoforged.bus.api.Event;

/**
 * 客户端生命周期事件基类门面（E11）。对应上游 {@code ClientLifecycleEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端启动/停止回调派发，无头 harness 不可触发。
 * 签名骨架自研，MC 客户端对象未落地。</p>
 */
public abstract class ClientLifecycleEvent extends Event {
    protected ClientLifecycleEvent() {
    }
}
