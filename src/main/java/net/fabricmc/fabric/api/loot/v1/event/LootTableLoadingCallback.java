package net.fabricmc.fabric.api.loot.v1.event;


/**
 * Fabric deprecated 旧版回调门面（B2 保真度镜像）。对应上游 {@code net.fabricmc.fabric.api.loot.v1.event.LootTableLoadingCallback}。
 *
 * <p>上游已标记 {@code @Deprecated}；本壳保留废弃标记。BLOCKED-on-real-MC：回调/注册/MC 求值在无头环境未验证；MC 对象以 Object 占位。</p>
 */
    @Deprecated
public interface LootTableLoadingCallback {
    public static final Object EVENT = null;

    public Object set(Object... args);
    public Object onLootTableLoading(Object... args);

    public static interface LootTableSetter {
    }
}
