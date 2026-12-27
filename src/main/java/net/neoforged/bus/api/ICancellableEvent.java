package net.neoforged.bus.api;

/**
 * 可取消事件标记。对应 NeoForge {@code net.neoforged.bus.api.ICancellableEvent}。
 *
 * <p>实现类自行持有取消标志；总线派发后通过 {@link #isCanceled()} 读取状态。
 * 上游 20.2+ 起可取消事件实现本接口（不再使用 {@code @Cancelable} 注解）。</p>
 */
public interface ICancellableEvent {

    /**
     * @return 事件是否已被取消
     */
    boolean isCanceled();

    /**
     * 设置取消标志。
     *
     * @param canceled 取消状态
     */
    void setCanceled(boolean canceled);
}
