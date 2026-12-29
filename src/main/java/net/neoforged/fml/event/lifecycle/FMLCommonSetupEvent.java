package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 通用设置事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent}。
 *
 * <p>两侧公共阶段，可在并行派发中经 {@link #enqueueWork} 回主线程。</p>
 */
public final class FMLCommonSetupEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public FMLCommonSetupEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
