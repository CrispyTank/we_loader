package net.neoforged.neoforge.capabilities;

/**
 * 方块/方块实体能力提供接口壳。对应上游 {@code IBlockCapabilityProvider}。
 *
 * <p>B1 纯接口壳：真实方块能力解析为 B2（BLOCKED-on-real-MC）。
 * 参数类型以上游 EventBus/能力源码为准，待复核。</p>
 *
 * @param <T> 能力类型占位
 */
@FunctionalInterface
public interface IBlockCapabilityProvider<T> {

    /**
     * 取得方块能力。
     *
     * @param block   方块对象占位
     * @param state   方块状态占位
     * @param context 访问上下文占位
     * @return 能力实例；缺失返回 null
     */
    T getCapability(Object block, Object state, Object context);
}
