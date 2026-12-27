package net.neoforged.neoforge.client.event.lifecycle;

/**
 * 客户端生命周期事件门面（E11）。对应上游 {@code ClientStoppingEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端回调派发，无头 harness 不可触发；MC 客户端对象未落地。</p>
 */
public class ClientStoppingEvent extends ClientLifecycleEvent {
    protected ClientStoppingEvent() {
    }
}
