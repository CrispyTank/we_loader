package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.IModBusEvent;

/**
 * 模组间通信入队事件。对应 FML {@code net.neoforged.fml.event.lifecycle.InterModEnqueueEvent}。
 *
 * <p>自研兼容实现：无参构造，继承 {@link Event} 并标记 {@link IModBusEvent}。访问器未在
 * 二进制核对，BLOCKED-on-real-MC。</p>
 */
public final class InterModEnqueueEvent extends Event implements IModBusEvent {

    /**
     * 构造事件实例。
     */
    public InterModEnqueueEvent() {
    }
}
