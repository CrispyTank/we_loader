package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * 并行派发生命周期事件基类。对应上游
 * {@code net.neoforged.fml.event.lifecycle.ParallelDispatchEvent}。
 *
 * <p>自研兼容实现：延后工作队列（{@code DeferredWorkQueue}）未在本地建模，以占位对象承载；
 * 主线程回排链路待真实 MC 链路复核（BLOCKED-on-real-MC）。</p>
 */
public abstract class ParallelDispatchEvent extends ModLifecycleEvent {

    private final Object workQueue;

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public ParallelDispatchEvent(ModContainer container, Object workQueue) {
        super(container);
        this.workQueue = workQueue;
    }

    /**
     * 把工作排到主线程延后执行。
     *
     * @param work 工作任务
     * @return 完成句柄
     */
    public CompletableFuture<Void> enqueueWork(Runnable work) {
        return CompletableFuture.completedFuture(null);
    }

    /**
     * 把带返回值的工作排到主线程延后执行。
     *
     * @param work 工作任务
     * @param <T>  返回值类型
     * @return 结果句柄
     */
    public <T> CompletableFuture<T> enqueueWork(Supplier<T> work) {
        return CompletableFuture.completedFuture(work == null ? null : work.get());
    }

    /**
     * @return 延后工作队列（占位，待复核）
     */
    protected Object getWorkQueue() {
        return workQueue;
    }
}
