package net.neoforged.neoforge.capabilities;

/**
 * 能力提供函数式接口壳。对应上游 {@code ICapabilityProvider}。
 *
 * <p>B1 纯接口壳：运行时能力解析依赖 MC 对象（B2，BLOCKED-on-real-MC）。</p>
 *
 * @param <O> 持有能力的对象类型占位
 * @param <C> 上下文类型占位
 * @param <T> 能力类型占位
 */
@FunctionalInterface
public interface ICapabilityProvider<O, C, T> {

    /**
     * 取得能力实例。
     *
     * @param object  持有对象
     * @param context 上下文
     * @return 能力实例；缺失返回 null
     */
    T getCapability(O object, C context);
}
