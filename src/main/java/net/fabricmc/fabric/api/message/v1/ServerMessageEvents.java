package net.fabricmc.fabric.api.message.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.message.v1.ServerMessageEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ServerMessageEvents {
    public static final Event<Object> ALLOW_CHAT_MESSAGE = FabricEventRegistry.create("ServerMessageEvents.ALLOW_CHAT_MESSAGE");
    public static final Event<Object> ALLOW_GAME_MESSAGE = FabricEventRegistry.create("ServerMessageEvents.ALLOW_GAME_MESSAGE");
    public static final Event<Object> ALLOW_COMMAND_MESSAGE = FabricEventRegistry.create("ServerMessageEvents.ALLOW_COMMAND_MESSAGE");
    public static final Event<Object> CHAT_MESSAGE = FabricEventRegistry.create("ServerMessageEvents.CHAT_MESSAGE");
    public static final Event<Object> GAME_MESSAGE = FabricEventRegistry.create("ServerMessageEvents.GAME_MESSAGE");
    public static final Event<Object> COMMAND_MESSAGE = FabricEventRegistry.create("ServerMessageEvents.COMMAND_MESSAGE");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowChatMessage {
        boolean allowChatMessage(Object message, Object sender, Object params);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowGameMessage {
        boolean allowGameMessage(Object server, Object message, boolean overlay);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowCommandMessage {
        boolean allowCommandMessage(Object message, Object source, Object params);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ChatMessage {
        void onChatMessage(Object message, Object sender, Object params);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface GameMessage {
        void onGameMessage(Object server, Object message, boolean overlay);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface CommandMessage {
        void onCommandMessage(Object message, Object source, Object params);
    }
}
