package net.neoforged.fml.event.config;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.IModBusEvent;

/**
 * 配置事件门面。对应上游 {@code net.neoforged.fml.event.config.ModConfigEvent}。
 *
 * <p>自研兼容实现：模组私有总线事件；底层配置对象绑定待真实配置树复核。</p>
 */
public class ModConfigEvent extends Event implements IModBusEvent {

    private final ModConfig config;

    /**
     * @param config 所属配置
     */
    public ModConfigEvent(ModConfig config) {
        this.config = config;
    }

    /**
     * @return 所属配置
     */
    public ModConfig getConfig() {
        return config;
    }

    /** 配置加载事件。 */
    public static class Loading extends ModConfigEvent {
        /**
         * @param config 所属配置
         */
        public Loading(ModConfig config) {
            super(config);
        }
    }

    /** 配置重载事件。 */
    public static class Reloading extends ModConfigEvent {
        /**
         * @param config 所属配置
         */
        public Reloading(ModConfig config) {
            super(config);
        }
    }

    /** 配置卸载事件。 */
    public static class Unloading extends ModConfigEvent {
        /**
         * @param config 所属配置
         */
        public Unloading(ModConfig config) {
            super(config);
        }
    }
}
