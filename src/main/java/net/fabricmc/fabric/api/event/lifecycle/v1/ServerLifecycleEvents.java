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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ServerLifecycleEvents {
    public static final Event<Object> SERVER_STARTING = FabricEventRegistry.create("ServerLifecycleEvents.SERVER_STARTING");
    public static final Event<Object> SERVER_STARTED = FabricEventRegistry.create("ServerLifecycleEvents.SERVER_STARTED");
    public static final Event<Object> SERVER_STOPPING = FabricEventRegistry.create("ServerLifecycleEvents.SERVER_STOPPING");
    public static final Event<Object> SERVER_STOPPED = FabricEventRegistry.create("ServerLifecycleEvents.SERVER_STOPPED");
    public static final Event<Object> SYNC_DATA_PACK_CONTENTS = FabricEventRegistry.create("ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS");
    public static final Event<Object> START_DATA_PACK_RELOAD = FabricEventRegistry.create("ServerLifecycleEvents.START_DATA_PACK_RELOAD");
    public static final Event<Object> END_DATA_PACK_RELOAD = FabricEventRegistry.create("ServerLifecycleEvents.END_DATA_PACK_RELOAD");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ServerStarting {
        void onServerStarting(Object server);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ServerStarted {
        void onServerStarted(Object server);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ServerStopping {
        void onServerStopping(Object server);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ServerStopped {
        void onServerStopped(Object server);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface SyncDataPackContents {
        void onSyncDataPackContents(Object player, boolean joined);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface StartDataPackReload {
        void startDataPackReload(Object server, Object resourceManager);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface EndDataPackReload {
        void endDataPackReload(Object server, Object resourceManager, boolean success);
    }
}
