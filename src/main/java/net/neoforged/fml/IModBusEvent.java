package net.neoforged.fml;

/**
 * 模组私有总线事件标记接口。对应 FML {@code net.neoforged.fml.IModBusEvent}。
 *
 * <p>实现本接口的事件只能在模组私有 FML 总线派发，不能上到全局游戏总线。空标记，无方法。</p>
 */
public interface IModBusEvent {
}
