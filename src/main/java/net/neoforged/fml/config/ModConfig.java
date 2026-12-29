package net.neoforged.fml.config;

import net.neoforged.fml.ModContainer;

/**
 * 模组配置门面。对应上游 {@code net.neoforged.fml.config.ModConfig}。
 *
 * <p>自研兼容实现：持有配置类型、规范、文件名与所属容器；底层配置文件读写与
 * 重载事件派发待真实配置树复核（BLOCKED-on-real-MC）。</p>
 */
public final class ModConfig {

    private final Type type;
    private final IConfigSpec spec;
    private final String fileName;
    private final ModContainer container;

    /**
     * @param type      配置类型
     * @param spec      配置规范
     * @param container 所属容器
     * @param fileName  配置文件名
     */
    public ModConfig(Type type, IConfigSpec spec, ModContainer container, String fileName) {
        this.type = type;
        this.spec = spec;
        this.container = container;
        this.fileName = fileName;
    }

    /**
     * @return 配置类型
     */
    public Type getType() {
        return type;
    }

    /**
     * @return 配置文件名
     */
    public String getFileName() {
        return fileName;
    }

    /**
     * @return 配置规范
     */
    public IConfigSpec getSpec() {
        return spec;
    }

    /**
     * @return 所属模组 id
     */
    public String getModId() {
        return container == null ? null : container.getModId();
    }

    /**
     * @return 已加载配置句柄；未加载返回 null
     */
    public IConfigSpec.ILoadedConfig getLoadedConfig() {
        return null;
    }

    /**
     * @return 配置文件路径；未加载或内存配置返回 null
     */
    public Object getFullPath() {
        return null;
    }

    /**
     * 配置类型。
     */
    public enum Type {
        /** 双侧本地配置，不同步。 */
        LOCAL,
        /** 仅客户端配置。 */
        CLIENT,
        /** 服务端同步配置。 */
        SYNCED,
        /** 启动期配置。 */
        STARTUP;

        /**
         * @return 类型小写标识（扩展位）
         */
        public String extension() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
