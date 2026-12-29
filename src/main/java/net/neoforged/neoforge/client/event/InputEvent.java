package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * 客户端事件门面（B2 保真度镜像）。对应上游 {@code InputEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端渲染/输入/音频回调派发，无头 harness 不可触发；MC 对象以 Object 占位。</p>
 */
public abstract class InputEvent extends net.neoforged.bus.api.Event {

    public static abstract class MouseButton extends InputEvent {

        public static class Pre extends MouseButton implements ICancellableEvent {
        }

        public static class Post extends MouseButton {
        }
    }

    public static class MouseScrollingEvent extends InputEvent implements ICancellableEvent {
    }

    public static class Key extends InputEvent {
    }

    public static class InteractionKeyMappingTriggered extends InputEvent implements ICancellableEvent {
    }
}
