package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.IModBusEvent;

/**
 * 客户端事件门面（B2 保真度镜像）。对应上游 {@code EntityRenderersEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端渲染/输入/音频回调派发，无头 harness 不可触发；MC 对象以 Object 占位。</p>
 */
public abstract class EntityRenderersEvent extends net.neoforged.bus.api.Event implements IModBusEvent {

    public static class RegisterLayerDefinitions extends EntityRenderersEvent {
    }

    public static class RegisterRenderers extends EntityRenderersEvent {
    }

    public static class AddLayers extends EntityRenderersEvent {
    }

    public static class CreateSkullModels extends EntityRenderersEvent {
    }
}
