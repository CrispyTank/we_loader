package io.weloader.api.context;

import io.weloader.api.event.EventBus;
import io.weloader.api.registry.Registry;

/**
 * 模组上下文：加载器在入口方法/事件订阅方法中向模组暴露的门面。
 *
 * <p>提供模组自身元数据、日志、事件总线与注册表。</p>
 */
public final class ModContext {

    private final String modId;
    private final String name;
    private final String version;
    private final ModLogger logger;
    private final EventBus bus;
    private final Registry<Object> registry;

    /**
     * 构造上下文（由加载器内部创建，模组无需自行构造）。
     *
     * @param modId    模组 id
     * @param name     模组显示名
     * @param version  模组版本
     * @param logger   模组日志门面
     * @param bus      事件总线
     * @param registry 模组注册表
     */
    public ModContext(String modId, String name, String version, ModLogger logger,
                      EventBus bus, Registry<Object> registry) {
        this.modId = modId;
        this.name = name;
        this.version = version;
        this.logger = logger;
        this.bus = bus;
        this.registry = registry;
    }

    /**
     * @return 模组 id
     */
    public String getModId() {
        return modId;
    }

    /**
     * @return 模组显示名
     */
    public String getName() {
        return name;
    }

    /**
     * @return 模组版本
     */
    public String getVersion() {
        return version;
    }

    /**
     * @return 模组日志门面
     */
    public ModLogger getLogger() {
        return logger;
    }

    /**
     * @return 全局事件总线
     */
    public EventBus getBus() {
        return bus;
    }

    /**
     * @return 模组私有注册表
     */
    public Registry<Object> getRegistry() {
        return registry;
    }
}
