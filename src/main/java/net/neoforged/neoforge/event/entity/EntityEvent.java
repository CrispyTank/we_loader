package net.neoforged.neoforge.event.entity;

import net.neoforged.bus.api.Event;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.entity.EntityEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class EntityEvent extends Event {
    private final Object payload;

    protected EntityEvent() { this(null); }

    protected EntityEvent(Object payload) { this.payload = payload; }

    /** @return 事件关联的 MC 对象（BLOCKED-on-real-MC，无头环境返回 null 占位） */
    public Object getEntity() { return payload; }

    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class EntityConstructing extends EntityEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class EnteringSection extends EntityEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Size extends EntityEvent { }
}
