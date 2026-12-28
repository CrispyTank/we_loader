package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.IModBusEvent;

/**
 * 通用初始化事件。对应 FML {@code net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent}。
 *
 * <p>自研兼容实现：无参构造，继承 {@link Event} 并标记 {@link IModBusEvent}。
 * 访问器（{@code enqueueWork}、{@code getModEventBus}、{@code getContainer} 等）未在
 * 二进制核对，BLOCKED-on-real-MC。</p>
 */
public final class FMLCommonSetupEvent extends Event implements IModBusEvent {

    /**
     * 构造事件实例。
     */
    public FMLCommonSetupEvent() {
    }
}
