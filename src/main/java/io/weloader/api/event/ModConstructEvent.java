package io.weloader.api.event;

import io.weloader.mod.LoadStage;
import io.weloader.mod.ModSide;

/**
 * 模组构造阶段事件：入口类实例化、上下文绑定后派发。
 */
public final class ModConstructEvent extends ModLifecycleEvent {

    /**
     * @param side 运行侧别
     */
    public ModConstructEvent(ModSide side) {
        super(LoadStage.CONSTRUCT, side);
    }
}
