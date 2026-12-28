package net.neoforged.neoforge.event.entity.living;

import net.neoforged.neoforge.event.entity.EntityEvent;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.entity.living.LivingEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class LivingEvent extends EntityEvent {
    private final Object payload;

    protected LivingEvent() { this(null); }

    protected LivingEvent(Object payload) { this.payload = payload; }

    /** @return 事件关联的 MC 对象（BLOCKED-on-real-MC，无头环境返回 null 占位） */
    public Object getEntity() { return payload; }

    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class LivingJumpEvent extends LivingEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class LivingVisibilityEvent extends LivingEvent { }
}
