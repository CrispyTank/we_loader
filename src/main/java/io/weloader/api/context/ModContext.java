package io.weloader.api.context;

import io.weloader.api.config.ModConfig;
import io.weloader.api.event.EventBus;
import io.weloader.api.registry.ContentRegistry;
import io.weloader.api.registry.Registry;

/**
 * 模组上下文：加载器在入口方法/事件订阅方法中向模组暴露的门面。
 *
 * <p>提供模组自身元数据、日志、事件总线、通用注册表、内容描述符注册表与配置门面。</p>
 */
public final class ModContext {

    private final String modId;
    private final String name;
    private final String version;
    private final ModLogger logger;
    private final EventBus bus;
    private final Registry<Object> registry;
    private final ContentRegistry contentRegistry;
    private final ModConfig config;

    /**
     * 构造上下文（由加载器内部创建，模组无需自行构造）。
     *
     * @param modId           模组 id
     * @param name            模组显示名
     * @param version         模组版本
     * @param logger          模组日志门面
     * @param bus             事件总线
     * @param registry        通用模组注册表
     * @param contentRegistry 内容描述符注册表
     * @param config          配置门面
     */
    public ModContext(String modId, String name, String version, ModLogger logger,
                      EventBus bus, Registry<Object> registry,
                      ContentRegistry contentRegistry, ModConfig config) {
        this.modId = modId;
        this.name = name;
        this.version = version;
        this.logger = logger;
        this.bus = bus;
        this.registry = registry;
        this.contentRegistry = contentRegistry;
        this.config = config;
    }

    /**
     * @return 模组 id
     */
    public String getModId() {
        return modId;
    }

    /**
     * @return 模组命名空间（同模组 id）
     */
    public String getNamespace() {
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
     * @return 通用模组私有注册表
     */
    public Registry<Object> getRegistry() {
        return registry;
    }

    /**
     * @return 内容描述符注册表（物品/方块/实体类型等，待世界挂接）
     */
    public ContentRegistry getContentRegistry() {
        return contentRegistry;
    }

    /**
     * @return 模组配置门面（内存态，待配置文件挂接）
     */
    public ModConfig getConfig() {
        return config;
    }
}
