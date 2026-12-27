package io.example.nf;

import io.weloader.api.context.ModContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModInfo;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * NeoForge 格式示例模组。
 *
 * <p>真实调用 FML 兼容门面：构造期从 {@link FMLJavaModLoadingContext} 取模组私有总线并
 * 订阅 {@link FMLCommonSetupEvent}；INIT 阶段由加载器派发该事件。初始化时经
 * {@link ModList} 回查容器与元数据。</p>
 */
@Mod(modId = "neoforge-format-example", name = "NeoForge 格式示例模组",
        version = "1.0.0", authors = "WE Loader Team")
public class NeoForgeMod {

    /**
     * 构造期订阅 FML 生命周期事件。
     */
    public NeoForgeMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(FMLCommonSetupEvent.class, this::onCommonSetup);
    }

    /**
     * 主类初始化方法（兼容层约定方法映射到 INIT 阶段）。
     *
     * @param ctx 模组上下文
     */
    public void onInit(ModContext ctx) {
        ModContainer self = ModList.get().getModContainerById("neoforge-format-example")
                .orElseThrow(() -> new IllegalStateException("自身容器未登记"));
        ModInfo info = self.getModInfo();
        System.out.println("[neoforge] ModList 取容器成功: id=" + info.getModId()
                + " name=" + info.getDisplayName()
                + " version=" + info.getVersionString()
                + " loaded=" + ModList.get().isLoaded(info.getModId()));
    }

    /**
     * 通用初始化事件回调（FML 生命周期事件）。
     *
     * @param event 事件实例
     */
    private void onCommonSetup(FMLCommonSetupEvent event) {
        System.out.println("[neoforge] FMLCommonSetupEvent 事件订阅被触发");
    }
}
