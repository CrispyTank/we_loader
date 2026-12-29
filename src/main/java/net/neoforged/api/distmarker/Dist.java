package net.neoforged.api.distmarker;

/**
 * 运行环境侧别门面。对应上游 {@code net.neoforged.api.distmarker.Dist}。
 *
 * <p>自研兼容枚举：与上游常量对齐；不绑定 MC 运行时。无头环境下的当前侧别判定
 * 待真实 MC 链路复核（BLOCKED-on-real-MC）。</p>
 */
public enum Dist {

    /** 客户端环境。 */
    CLIENT,

    /** 专用服务端环境。 */
    DEDICATED_SERVER
}
