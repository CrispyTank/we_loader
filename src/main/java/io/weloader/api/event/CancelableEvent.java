package io.weloader.api.event;

/**
 * 可取消事件基类。订阅者可在处理过程中标注事件已取消；后续链路（世界挂接点、
 * 下游订阅者）应在派发完成后检查 {@link #isCanceled()} 再决定是否执行对应动作。
 *
 * <p>取消标志不中断当前总线派发：其余订阅者仍会被调用，异常隔离语义保持不变。</p>
 */
public abstract class CancelableEvent extends Event {

    private boolean canceled;

    /**
     * 构造可取消事件（无发布者）。
     */
    protected CancelableEvent() {
        super();
    }

    /**
     * 构造可取消事件并指定发布者。
     *
     * @param source 发布者对象
     */
    protected CancelableEvent(Object source) {
        super(source);
    }

    /**
     * @return 事件是否已被取消
     */
    public boolean isCanceled() {
        return canceled;
    }

    /**
     * 标注事件取消状态。
     *
     * @param canceled 取消状态
     */
    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }

    /**
     * 便捷方法：把事件标记为已取消。
     */
    public void cancel() {
        this.canceled = true;
    }
}
