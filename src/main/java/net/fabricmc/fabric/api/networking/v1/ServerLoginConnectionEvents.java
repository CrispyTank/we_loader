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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ServerLoginConnectionEvents {
    public static final Event<Object> INIT = FabricEventRegistry.create("ServerLoginConnectionEvents.INIT");
    public static final Event<Object> QUERY_START = FabricEventRegistry.create("ServerLoginConnectionEvents.QUERY_START");
    public static final Event<Object> DISCONNECT = FabricEventRegistry.create("ServerLoginConnectionEvents.DISCONNECT");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Init {
        void onLoginInit(Object handler, Object server);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface QueryStart {
        void onLoginStart(Object handler, Object server, Object sender, Object synchronizer);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Disconnect {
        void onLoginDisconnect(Object handler, Object server);
    }
}
