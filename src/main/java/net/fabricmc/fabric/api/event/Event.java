package net.fabricmc.fabric.api.event;

import net.fabricmc.fabric.api.util.Identifier;

/**
 * Fabric 事件基类门面。对应上游 {@code net.fabricmc.fabric.api.event.Event}。
 *
 * <p>自研兼容实现：数组式回调注册表；invoker 由 {@link EventFactory} 生成。
 * 事件派发在真实 MC 生命周期/世界/客户端回调中触发，无头环境仅验证注册位与回调清单，
 * 触发链路为 BLOCKED-on-real-MC（无头环境未验证）。</p>
 *
 * @param <T> 监听类型
 */
public abstract class Event<T> {
    /**
     * 当前 invoker 实例（聚合全部已登记监听）。
     */
    protected volatile T invoker;

    /**
     * @return 聚合全部监听的 invoker 实例
     */
    public final T invoker() {
        return invoker;
    }

    /**
     * 在默认阶段注册监听。
     *
     * @param listener 监听实例
     */
    public abstract void register(T listener);

    /** 默认阶段标识。 */
    public static final Identifier DEFAULT_PHASE = new Identifier("fabric", "default");

    /**
     * 指定阶段注册监听（本层仅保留签名位，阶段排序为待复核占位）。
     *
     * @param phase    阶段标识
     * @param listener 监听实例
     */
    public void register(Identifier phase, T listener) {
        register(listener);
    }

    /**
     * 声明阶段顺序依赖（本层为待复核占位，不参与排序）。
     *
     * @param firstPhase 先执行阶段
     * @param secondPhase 后执行阶段
     */
    public void addPhaseOrdering(Identifier firstPhase, Identifier secondPhase) {
        // 阶段排序待复核：BLOCKED-on-real-MC
    }
}
