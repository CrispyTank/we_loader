package net.fabricmc.fabric.api.event.player;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class PlayerBlockBreakEvents {
    public static final Event<Object> BEFORE = FabricEventRegistry.create("PlayerBlockBreakEvents.BEFORE");
    public static final Event<Object> AFTER = FabricEventRegistry.create("PlayerBlockBreakEvents.AFTER");
    public static final Event<Object> CANCELED = FabricEventRegistry.create("PlayerBlockBreakEvents.CANCELED");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Before {
        boolean beforeBlockBreak(Object world, Object player, Object pos, Object state, Object blockEntity);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface After {
        void afterBlockBreak(Object world, Object player, Object pos, Object state, Object blockEntity);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Canceled {
        void onBlockBreakCanceled(Object world, Object player, Object pos, Object state, Object blockEntity);
    }
}
