package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;

/**
 * 客户端事件门面（B2 保真度镜像）。对应上游 {@code ContainerScreenEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端渲染/输入/音频回调派发，无头 harness 不可触发；MC 对象以 Object 占位。</p>
 */
public abstract class ContainerScreenEvent extends net.neoforged.bus.api.Event {

    public static abstract class Render extends ContainerScreenEvent {

        public static class Foreground extends Render {
        }
    }
}
