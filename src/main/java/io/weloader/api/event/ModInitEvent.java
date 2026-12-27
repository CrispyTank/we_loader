package io.weloader.api.event;

import io.weloader.mod.LoadStage;
import io.weloader.mod.ModSide;

/**
 * 模组初始化阶段事件：INIT 阶段、入口初始化回调前后派发。
 */
public final class ModInitEvent extends ModLifecycleEvent {

    /**
     * @param side 运行侧别
     */
    public ModInitEvent(ModSide side) {
        super(LoadStage.INIT, side);
    }
}
