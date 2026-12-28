package net.neoforged.bus.api;

/**
 * 可取消事件标记。对应上游 {@code net.neoforged.bus.api.ICancellableEvent}（bus 8.0.5）。
 *
 * <p>实现类应继承 {@link Event}，取消标志由 {@code Event} 包私有字段承载；本接口默认方法
 * 直接读写该字段。若实现类自行重写取消存取（如既有 B2 事件壳保留自有标志位），以重写为准。
 * 上游 20.2+ 起可取消事件实现本接口（不再使用 {@code @Cancelable} 注解）。</p>
 */
public interface ICancellableEvent {

    /**
     * 设置取消标志。
     *
     * <p>默认实现把状态写入 {@link Event} 的包私有字段；实现类如需在取消时附加反应，
     * 可重写本方法并调用 {@code ICancellableEvent.super.setCanceled(...)}。</p>
     *
     * @param canceled 取消状态
     */
    default void setCanceled(boolean canceled) {
        ((Event) this).isCanceled = canceled;
    }

    /**
     * @return 事件是否已被取消
     */
    default boolean isCanceled() {
        return ((Event) this).isCanceled;
    }
}
