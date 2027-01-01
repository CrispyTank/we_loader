package net.fabricmc.fabric.api.client.event.lifecycle.v1;

import io.weloader.core.compat.event.FabricEventRegistry;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.util.Identifier;
import net.fabricmc.fabric.api.util.TriState;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.Function;
import java.util.function.BiFunction;

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ClientTickEvents {
    public static final Event<Object> START_CLIENT_TICK = FabricEventRegistry.create("ClientTickEvents.START_CLIENT_TICK");
    public static final Event<Object> END_CLIENT_TICK = FabricEventRegistry.create("ClientTickEvents.END_CLIENT_TICK");
    public static final Event<Object> START_WORLD_TICK = FabricEventRegistry.create("ClientTickEvents.START_WORLD_TICK");
    public static final Event<Object> END_WORLD_TICK = FabricEventRegistry.create("ClientTickEvents.END_WORLD_TICK");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface StartTick {
        void onStartTick(Object client);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface EndTick {
        void onEndTick(Object client);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface StartWorldTick {
        void onStartTick(Object world);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface EndWorldTick {
        void onEndTick(Object world);
    }
}
