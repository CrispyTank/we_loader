package net.neoforged.neoforge.event.server;

import net.neoforged.bus.api.Event;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.server.ServerLifecycleEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class ServerLifecycleEvent extends Event {
    private final Object payload;

    protected ServerLifecycleEvent() { this(null); }

    protected ServerLifecycleEvent(Object payload) { this.payload = payload; }

    /** @return 事件关联的 MC 对象（BLOCKED-on-real-MC，无头环境返回 null 占位） */
    public Object getServer() { return payload; }

}
