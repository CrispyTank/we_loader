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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ServerLivingEntityEvents {
    public static final Event<Object> ALLOW_DAMAGE = FabricEventRegistry.create("ServerLivingEntityEvents.ALLOW_DAMAGE");
    public static final Event<Object> ALLOW_DEATH = FabricEventRegistry.create("ServerLivingEntityEvents.ALLOW_DEATH");
    public static final Event<Object> AFTER_DEATH = FabricEventRegistry.create("ServerLivingEntityEvents.AFTER_DEATH");
    public static final Event<Object> MOB_CONVERSION = FabricEventRegistry.create("ServerLivingEntityEvents.MOB_CONVERSION");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowDamage {
        boolean allowDamage(Object entity, Object source, float amount);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowDeath {
        boolean allowDeath(Object entity, Object damageSource, float damageAmount);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterDeath {
        void afterDeath(Object entity, Object damageSource);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface MobConversion {
        void onConversion(Object previous, Object converted, boolean keepEquipment);
    }
}
