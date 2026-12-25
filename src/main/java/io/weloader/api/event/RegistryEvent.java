package io.weloader.api.event;

/**
 * 注册表事件：模组在注册阶段派发的内置标记事件，
 * 订阅者可借此完成内容（物品、方块、配置项等）的注册。
 */
public class RegistryEvent extends Event {

    /** 注册目标名称（可为 null，表示通用注册表）。 */
    private final String registryName;

    /**
     * 构造通用注册表事件。
     */
    public RegistryEvent() {
        this.registryName = null;
    }

    /**
     * 构造指定注册表名称的事件。
     *
     * @param registryName 注册表名称
     */
    public RegistryEvent(String registryName) {
        this.registryName = registryName;
    }

    /**
     * @return 注册表名称，可能为 null
     */
    public String getRegistryName() {
        return registryName;
    }
}
