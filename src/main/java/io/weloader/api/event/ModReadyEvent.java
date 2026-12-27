package io.weloader.api.event;

import io.weloader.mod.LoadStage;
import io.weloader.mod.ModSide;

/**
 * 加载器就绪事件：READY 阶段、全部模组生命周期完成后派发。
 */
public final class ModReadyEvent extends ModLifecycleEvent {

    /**
     * @param side 运行侧别
     */
    public ModReadyEvent(ModSide side) {
        super(LoadStage.READY, side);
    }
}
