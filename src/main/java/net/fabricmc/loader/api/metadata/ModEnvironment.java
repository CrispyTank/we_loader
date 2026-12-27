package net.fabricmc.loader.api.metadata;

import net.fabricmc.api.EnvType;

/**
 * 模组适用环境。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.ModEnvironment}。
 */
public enum ModEnvironment {

    /** 双侧通用。 */
    UNIVERSAL,

    /** 仅客户端。 */
    CLIENT,

    /** 仅服务端。 */
    SERVER;

    /**
     * 判断是否匹配指定环境侧别。
     *
     * @param type 环境侧别
     * @return 通用恒匹配；否则按侧别相等匹配
     */
    public boolean matches(EnvType type) {
        if (type == null) {
            return false;
        }
        return this == UNIVERSAL || name().equals(type.name());
    }
}
