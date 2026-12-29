package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

/**
 * 模组构造事件。对应上游
 * {@code net.neoforged.fml.event.lifecycle.FMLConstructModEvent}。
 *
 * <p>模组构造完成、首次可注册监听器时派发。</p>
 */
public final class FMLConstructModEvent extends ParallelDispatchEvent {

    /**
     * @param container 所属模组容器
     * @param workQueue 延后工作队列（占位）
     */
    public FMLConstructModEvent(ModContainer container, Object workQueue) {
        super(container, workQueue);
    }
}
