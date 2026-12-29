package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;

/**
 * 客户端事件门面（B2 保真度镜像）。对应上游 {@code ViewportEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端渲染/输入/音频回调派发，无头 harness 不可触发；MC 对象以 Object 占位。</p>
 */
public abstract class ViewportEvent extends net.neoforged.bus.api.Event {

    public static class RenderFog extends ViewportEvent {
    }

    public static class ComputeFogColor extends ViewportEvent {
    }

    public static class ComputeCameraAngles extends ViewportEvent {
    }

    public static class ComputeFov extends ViewportEvent {
    }
}
