package net.fabricmc.fabric.api.entity.event.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ServerEntityWorldChangeEvents {
    public static final Event<Object> AFTER_ENTITY_CHANGE_WORLD = FabricEventRegistry.create("ServerEntityWorldChangeEvents.AFTER_ENTITY_CHANGE_WORLD");
    public static final Event<Object> AFTER_PLAYER_CHANGE_WORLD = FabricEventRegistry.create("ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterEntityChange {
        void afterChangeWorld(Object originalEntity, Object newEntity, Object origin, Object destination);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterPlayerChange {
        void afterChangeWorld(Object player, Object origin, Object destination);
    }
}
