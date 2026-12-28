package net.neoforged.neoforge.event.entity;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.IModBusEvent;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public class EntityAttributeModificationEvent extends Event implements IModBusEvent {
    public EntityAttributeModificationEvent() { }
}
