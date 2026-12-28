package net.neoforged.neoforge.event.entity.player;
import net.neoforged.bus.api.ICancellableEvent;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.entity.player.PlayerXpEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class PlayerXpEvent extends PlayerEvent {
    protected PlayerXpEvent() { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class PickupXp extends PlayerXpEvent implements ICancellableEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class XpChange extends PlayerXpEvent implements ICancellableEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class LevelChange extends PlayerXpEvent implements ICancellableEvent { }
}
