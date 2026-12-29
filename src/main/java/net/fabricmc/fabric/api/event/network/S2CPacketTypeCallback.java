package net.fabricmc.fabric.api.event.network;


/**
 * Fabric deprecated 旧版回调门面（B2 保真度镜像）。对应上游 {@code net.fabricmc.fabric.api.event.network.S2CPacketTypeCallback}。
 *
 * <p>上游已标记 {@code @Deprecated}；本壳保留废弃标记。BLOCKED-on-real-MC：回调/注册/MC 求值在无头环境未验证；MC 对象以 Object 占位。</p>
 */
    @Deprecated
public interface S2CPacketTypeCallback {
    public static final Object REGISTERED = null;
    public static final Object UNREGISTERED = null;

    public Object accept(Object... args);
}
