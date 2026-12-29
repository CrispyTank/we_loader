package net.fabricmc.fabric.api.network;


/**
 * Fabric deprecated 旧版回调门面（B2 保真度镜像）。对应上游 {@code net.fabricmc.fabric.api.network.PacketContext}。
 *
 * <p>上游已标记 {@code @Deprecated}；本壳保留废弃标记。BLOCKED-on-real-MC：回调/注册/MC 求值在无头环境未验证；MC 对象以 Object 占位。</p>
 */
    @Deprecated
public interface PacketContext {
    public Object getPacketEnvironment(Object... args);
    public Object getPlayer(Object... args);
    public Object getTaskQueue(Object... args);
}
