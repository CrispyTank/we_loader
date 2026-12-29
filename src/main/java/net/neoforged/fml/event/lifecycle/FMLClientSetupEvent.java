package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 客户端设置事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.FMLClientSetupEvent}。
 *
 * <p>仅客户端派发；可在并行派发中经 {@link #enqueueWork} 回主线程。</p>
 */
public final class FMLClientSetupEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public FMLClientSetupEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
