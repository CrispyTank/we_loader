package net.neoforged.neoforge.registries;

/**
 * 数据包注册表事件家族壳。对应上游 {@code DataPackRegistryEvent}。
 *
 * <p>B1 纯事件标记壳；真实数据包注册表同步为 B2（BLOCKED-on-real-MC）。
 * 家族内 {@code NewRegistry/Reload} 等子事件待真实链路复核后拆分。</p>
 */
public final class DataPackRegistryEvent {

    /** 构造事件实例。 */
    public DataPackRegistryEvent() {
    }
}
