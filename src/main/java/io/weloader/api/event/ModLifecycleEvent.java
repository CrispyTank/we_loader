package io.weloader.api.event;

import io.weloader.mod.LoadStage;
import io.weloader.mod.ModSide;

/**
 * 模组生命周期事件基类：携带所处阶段与运行侧别。
 *
 * <p>由加载器在对应生命周期阶段向总线派发，模组订阅后可在挂载动作前/后介入。
 * 事件描述的是加载器内部生命周期，尚未对接 MC 世界/注册表（待世界挂接）。</p>
 */
public abstract class ModLifecycleEvent extends Event {

    private final LoadStage stage;
    private final ModSide side;

    /**
     * @param stage 所处生命周期阶段
     * @param side  运行侧别
     */
    protected ModLifecycleEvent(LoadStage stage, ModSide side) {
        this.stage = stage;
        this.side = side == null ? ModSide.MAIN : side;
    }

    /**
     * @return 所处生命周期阶段
     */
    public LoadStage getStage() {
        return stage;
    }

    /**
     * @return 运行侧别（MAIN / CLIENT / SERVER）
     */
    public ModSide getSide() {
        return side;
    }
}
