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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class EntitySleepEvents {
    public static final Event<Object> ALLOW_SLEEPING = FabricEventRegistry.create("EntitySleepEvents.ALLOW_SLEEPING");
    public static final Event<Object> START_SLEEPING = FabricEventRegistry.create("EntitySleepEvents.START_SLEEPING");
    public static final Event<Object> STOP_SLEEPING = FabricEventRegistry.create("EntitySleepEvents.STOP_SLEEPING");
    public static final Event<Object> ALLOW_BED = FabricEventRegistry.create("EntitySleepEvents.ALLOW_BED");
    public static final Event<Object> ALLOW_SLEEP_TIME = FabricEventRegistry.create("EntitySleepEvents.ALLOW_SLEEP_TIME");
    public static final Event<Object> ALLOW_NEARBY_MONSTERS = FabricEventRegistry.create("EntitySleepEvents.ALLOW_NEARBY_MONSTERS");
    public static final Event<Object> ALLOW_RESETTING_TIME = FabricEventRegistry.create("EntitySleepEvents.ALLOW_RESETTING_TIME");
    public static final Event<Object> MODIFY_SLEEPING_DIRECTION = FabricEventRegistry.create("EntitySleepEvents.MODIFY_SLEEPING_DIRECTION");
    public static final Event<Object> ALLOW_SETTING_SPAWN = FabricEventRegistry.create("EntitySleepEvents.ALLOW_SETTING_SPAWN");
    public static final Event<Object> SET_BED_OCCUPATION_STATE = FabricEventRegistry.create("EntitySleepEvents.SET_BED_OCCUPATION_STATE");
    public static final Event<Object> MODIFY_WAKE_UP_POSITION = FabricEventRegistry.create("EntitySleepEvents.MODIFY_WAKE_UP_POSITION");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowSleeping {
        Object allowSleep(Object player, Object sleepingPos);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface StartSleeping {
        void onStartSleeping(Object entity, Object sleepingPos);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface StopSleeping {
        void onStopSleeping(Object entity, Object sleepingPos);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowBed {
        Object allowBed(Object entity, Object sleepingPos, Object state, boolean vanillaResult);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowSleepTime {
        Object allowSleepTime(Object player, Object sleepingPos, boolean vanillaResult);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowNearbyMonsters {
        Object allowNearbyMonsters(Object player, Object sleepingPos, boolean vanillaResult);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowResettingTime {
        boolean allowResettingTime(Object player);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ModifySleepingDirection {
        Object modifySleepDirection(Object entity, Object sleepingPos, Object sleepingDirection);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowSettingSpawn {
        boolean allowSettingSpawn(Object player, Object sleepingPos);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface SetBedOccupationState {
        boolean setBedOccupationState(Object entity, Object sleepingPos, Object bedState, boolean occupied);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ModifyWakeUpPosition {
        Object modifyWakeUpPosition(Object entity, Object sleepingPos, Object bedState, Object wakeUpPos);
    }
}
