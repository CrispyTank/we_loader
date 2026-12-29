package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 模组间通信处理事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.InterModProcessEvent}。
 *
 * <p>阶段内经 {@link #getIMCStream()} 读取本模组收到的 IMC。</p>
 */
public final class InterModProcessEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public InterModProcessEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
