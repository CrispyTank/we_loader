package net.neoforged.fml;

/**
 * 延后工作队列门面。对应上游 {@code net.neoforged.fml.DeferredWorkQueue}。
 *
 * <p>自研兼容占位：生命周期事件经 {@code enqueueWork} 回排主线程；真实工作队列与线程
 * 绑定待真实 MC 链路接入（BLOCKED-on-real-MC）。</p>
 */
public final class DeferredWorkQueue {

    private DeferredWorkQueue() {
    }
}
