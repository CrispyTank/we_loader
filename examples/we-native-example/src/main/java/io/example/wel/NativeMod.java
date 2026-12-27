package io.example.wel;

import io.weloader.api.annotation.Entrypoint;
import io.weloader.api.annotation.EventHandler;
import io.weloader.api.annotation.Mod;
import io.weloader.api.config.ModConfig;
import io.weloader.api.context.ModContext;
import io.weloader.api.event.CancelableEvent;
import io.weloader.api.event.EventPriority;
import io.weloader.api.event.RegistryEvent;
import io.weloader.api.registry.BlockDescriptor;
import io.weloader.api.registry.ContentCategory;
import io.weloader.api.registry.ContentRegistry;
import io.weloader.api.registry.ItemDescriptor;

import java.util.ArrayList;
import java.util.List;

/**
 * WE Loader 原生示例模组。
 *
 * <p>演示新原生 API 面：内容描述符注册表（物品/方块，待世界挂接）、内存态配置门面、
 * 可取消事件与订阅优先级。注解独立描述模组，we.mod.json 提供同源元数据与入口类声明。</p>
 */
@Mod(id = "we-native-example", name = "WE 原生示例模组", version = "1.0.0", authors = "WE Loader Team")
public class NativeMod {

    /** 订阅优先级顺序探针（高优先级先于低优先级）。 */
    private final List<String> callOrder = new ArrayList<>();

    /**
     * 初始化入口：绑定到 INIT 阶段。
     *
     * @param ctx 模组上下文
     */
    @Entrypoint
    public void onInit(ModContext ctx) {
        ctx.getLogger().info("原生示例模组入口被调用: " + ctx.getModId());

        // 配置门面：定义并读取带默认值的配置项（内存态，待配置文件挂接）
        ModConfig config = ctx.getConfig();
        config.defineString("greeting", "hello");
        config.defineInt("max-items", 16);
        config.defineBoolean("enabled", true);
        ctx.getLogger().info("配置: greeting=" + config.getString("greeting", "?")
                + " max-items=" + config.getInt("max-items", 0)
                + " enabled=" + config.getBoolean("enabled", false));

        // 内容描述符注册表：登记物品与方块描述符（尚未落地 MC 世界，待世界挂接）
        ContentRegistry registry = ctx.getContentRegistry();
        registry.register(new ItemDescriptor("wel:ruby", "红宝石", "示例物品描述符"));
        registry.register(new BlockDescriptor("wel:ruby_block", "红宝石方块", "示例方块描述符"));
        ctx.getLogger().info("已登记内容描述符: " + registry.list(ContentCategory.ITEM).size()
                + " 物品, " + registry.list(ContentCategory.BLOCK).size() + " 方块");

        // 可取消事件 + 优先级派发演示
        DemoReloadEvent event = new DemoReloadEvent("demo");
        ctx.getBus().post(event);
        ctx.getLogger().info("可取消事件订阅顺序=" + callOrder
                + " canceled=" + event.isCanceled());

        ctx.getBus().post(new RegistryEvent());
    }

    /**
     * 通用注册表事件订阅占位方法。
     *
     * @param event 注册表事件
     */
    @EventHandler
    public void onRegistry(RegistryEvent event) {
        // 演示事件订阅：注册内容可在此写入 ctx.getRegistry()
    }

    /**
     * 高优先级订阅：先派发，标注事件取消。
     *
     * @param event 演示可取消事件
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onHighPriority(DemoReloadEvent event) {
        callOrder.add("high");
        event.cancel();
    }

    /**
     * 低优先级订阅：后派发，读取取消标志。
     *
     * @param event 演示可取消事件
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onLowPriority(DemoReloadEvent event) {
        callOrder.add("low");
    }

    /**
     * 演示用可取消事件。
     */
    public static final class DemoReloadEvent extends CancelableEvent {

        private final String reason;

        /**
         * @param reason 重载原因
         */
        public DemoReloadEvent(String reason) {
            this.reason = reason == null ? "" : reason;
        }

        /**
         * @return 重载原因
         */
        public String getReason() {
            return reason;
        }
    }
}
