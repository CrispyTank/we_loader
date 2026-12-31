package net.neoforged.fml.util.thread;

import net.neoforged.fml.LogicalSide;

/**
 * 有效逻辑侧别门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.util.thread.EffectiveSide}。
 *
 * <p>自研兼容实现：静态 {@link #get()} 签名按 1.20.1 上游源码对齐。上游依据线程组
 * （{@code SidedThreadGroup}）判定侧别；本地未建模线程组，默认返回客户端侧，
 * 真实线程组判定 BLOCKED-on-real-MC。</p>
 */
public final class EffectiveSide {

    private EffectiveSide() {
    }

    /**
     * @return 当前线程所属有效逻辑侧别
     */
    public static LogicalSide get() {
        return LogicalSide.CLIENT;
    }
}
