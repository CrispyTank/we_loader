package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 专用服务端设置事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent}。
 *
 * <p>仅专用服务端派发；可在并行派发中经 {@link #enqueueWork} 回主线程。</p>
 */
public final class FMLDedicatedServerSetupEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public FMLDedicatedServerSetupEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
