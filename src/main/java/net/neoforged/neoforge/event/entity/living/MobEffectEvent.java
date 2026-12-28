package net.neoforged.neoforge.event.entity.living;
import net.neoforged.bus.api.ICancellableEvent;

import net.neoforged.neoforge.event.entity.living.LivingEvent;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.entity.living.MobEffectEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class MobEffectEvent extends LivingEvent {
    protected MobEffectEvent() { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Remove extends MobEffectEvent implements ICancellableEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Applicable extends MobEffectEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static enum Result {
        APPLY, DEFAULT, DO_NOT_APPLY;
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Added extends MobEffectEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Expired extends MobEffectEvent implements ICancellableEvent { }
}
