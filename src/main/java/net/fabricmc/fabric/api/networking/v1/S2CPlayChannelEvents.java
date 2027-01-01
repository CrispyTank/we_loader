package net.fabricmc.fabric.api.networking.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.networking.v1.S2CPlayChannelEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class S2CPlayChannelEvents {
    public static final Event<Object> REGISTER = FabricEventRegistry.create("S2CPlayChannelEvents.REGISTER");
    public static final Event<Object> UNREGISTER = FabricEventRegistry.create("S2CPlayChannelEvents.UNREGISTER");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Register {
        void onChannelRegister(Object handler, Object sender, Object server, List channels);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Unregister {
        void onChannelUnregister(Object handler, Object sender, Object server, List channels);
    }
}
