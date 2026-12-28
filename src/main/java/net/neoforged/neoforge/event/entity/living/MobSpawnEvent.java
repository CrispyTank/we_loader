package net.neoforged.neoforge.event.entity.living;

import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.event.entity.EntityEvent;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.entity.living.MobSpawnEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class MobSpawnEvent extends EntityEvent {
    protected MobSpawnEvent() { }
    /** B2 嵌套事件门面：上游 extends Event（独立于 MobSpawnEvent）。BLOCKED-on-real-MC。 */
    public static class SpawnPlacementCheck extends Event { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static enum Result {
        SUCCEED, DEFAULT, FAIL;
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class PositionCheck extends MobSpawnEvent { }
}
