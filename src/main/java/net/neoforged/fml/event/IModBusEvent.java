package net.neoforged.fml.event;

/**
 * 模组私有总线事件标记接口。对应上游
 * {@code net.neoforged.fml.event.IModBusEvent}。
 *
 * <p>实现本接口的事件只能在模组私有 FML 总线派发，不能上到全局游戏总线。空标记，无方法。</p>
 *
 * <p>自研兼容实现：旧包 {@code net.neoforged.fml.IModBusEvent} 为遗留别名，B2 侧事件仍在引用。</p>
 */
public interface IModBusEvent extends net.neoforged.fml.IModBusEvent {
}
