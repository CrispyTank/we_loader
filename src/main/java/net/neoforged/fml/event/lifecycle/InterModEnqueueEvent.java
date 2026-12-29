package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 模组间通信入队事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.InterModEnqueueEvent}。
 *
 * <p>阶段内可经 {@link InterModComms#sendTo} 投递 IMC。</p>
 */
public final class InterModEnqueueEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public InterModEnqueueEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
