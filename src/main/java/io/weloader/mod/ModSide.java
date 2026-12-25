package io.weloader.mod;

/**
 * 模组运行侧别。
 */
public enum ModSide {

    /** 通用侧（主入口，服务端与客户端均加载）。 */
    MAIN,

    /** 仅客户端。 */
    CLIENT,

    /** 仅服务端。 */
    SERVER
}
