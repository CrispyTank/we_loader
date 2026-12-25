package io.weloader.api.event;

import io.weloader.mod.LoadStage;

/**
 * 生命周期事件：每个阶段切换时向总线广播一次，携带当前阶段。
 */
public final class LifecycleEvent extends Event {

    private final LoadStage stage;

    /**
     * 构造生命周期事件。
     *
     * @param stage 当前阶段
     */
    public LifecycleEvent(LoadStage stage) {
        this.stage = stage;
    }

    /**
     * @return 当前生命周期阶段
     */
    public LoadStage getStage() {
        return stage;
    }
}
