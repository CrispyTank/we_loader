package net.neoforged.fml.event.lifecycle;

/**
 * 通用初始化事件标记。对应 FML {@code net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent}。
 *
 * <p>自研兼容实现：在 INIT 阶段由加载器派发到各模组的 FML 事件总线。</p>
 */
public final class FMLCommonSetupEvent {

    /**
     * 构造事件实例。
     */
    public FMLCommonSetupEvent() {
    }
}
