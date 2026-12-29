package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 加载完成事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent}。
 *
 * <p>全部模组装载完毕后派发；可在并行派发中经 {@link #enqueueWork} 回主线程。</p>
 */
public final class FMLLoadCompleteEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public FMLLoadCompleteEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
