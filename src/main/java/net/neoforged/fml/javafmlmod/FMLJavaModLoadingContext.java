package net.neoforged.fml.javafmlmod;

import io.weloader.core.compat.neoforge.NeoBusRegistry;
import net.neoforged.bus.api.IEventBus;

/**
 * 模组 FML 上下文门面。对应 FML {@code net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext}。
 *
 * <p>自研兼容实现：取当前线程活跃模组对应的私有 FML 总线。</p>
 */
public final class FMLJavaModLoadingContext {

    private static final FMLJavaModLoadingContext INSTANCE = new FMLJavaModLoadingContext();

    private FMLJavaModLoadingContext() {
    }

    /**
     * @return 当前上下文门面单例
     */
    public static FMLJavaModLoadingContext get() {
        return INSTANCE;
    }

    /**
     * @return 当前模组的 FML 事件总线
     */
    public IEventBus getModEventBus() {
        return NeoBusRegistry.activeBus();
    }
}
