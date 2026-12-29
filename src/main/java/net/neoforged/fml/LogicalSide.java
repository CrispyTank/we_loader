package net.neoforged.fml;

/**
 * 逻辑侧别门面。对应上游 {@code net.neoforged.fml.LogicalSide}。
 *
 * <p>自研兼容枚举：与上游常量对齐；当前环境判定待真实 MC 链路复核（BLOCKED-on-real-MC）。</p>
 */
public enum LogicalSide {

    /** 逻辑客户端。 */
    CLIENT,

    /** 逻辑服务端。 */
    SERVER;

    /**
     * @return 是否逻辑客户端
     */
    public boolean isClient() {
        return this == CLIENT;
    }

    /**
     * @return 是否逻辑服务端
     */
    public boolean isServer() {
        return this == SERVER;
    }
}
