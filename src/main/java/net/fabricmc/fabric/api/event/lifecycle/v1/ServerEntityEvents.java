package net.fabricmc.fabric.api.event.lifecycle.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ServerEntityEvents {
    public static final Event<Object> ENTITY_LOAD = FabricEventRegistry.create("ServerEntityEvents.ENTITY_LOAD");
    public static final Event<Object> ENTITY_UNLOAD = FabricEventRegistry.create("ServerEntityEvents.ENTITY_UNLOAD");
    public static final Event<Object> EQUIPMENT_CHANGE = FabricEventRegistry.create("ServerEntityEvents.EQUIPMENT_CHANGE");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Load {
        void onLoad(Object entity, Object world);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Unload {
        void onUnload(Object entity, Object world);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface EquipmentChange {
        void onChange(Object livingEntity, Object equipmentSlot, Object previousStack, Object currentStack);
    }
}
