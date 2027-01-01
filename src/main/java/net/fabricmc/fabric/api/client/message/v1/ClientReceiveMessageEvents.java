package net.fabricmc.fabric.api.client.message.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ClientReceiveMessageEvents {
    public static final Event<Object> ALLOW_CHAT = FabricEventRegistry.create("ClientReceiveMessageEvents.ALLOW_CHAT");
    public static final Event<Object> ALLOW_GAME = FabricEventRegistry.create("ClientReceiveMessageEvents.ALLOW_GAME");
    public static final Event<Object> MODIFY_GAME = FabricEventRegistry.create("ClientReceiveMessageEvents.MODIFY_GAME");
    public static final Event<Object> CHAT = FabricEventRegistry.create("ClientReceiveMessageEvents.CHAT");
    public static final Event<Object> GAME = FabricEventRegistry.create("ClientReceiveMessageEvents.GAME");
    public static final Event<Object> CHAT_CANCELED = FabricEventRegistry.create("ClientReceiveMessageEvents.CHAT_CANCELED");
    public static final Event<Object> GAME_CANCELED = FabricEventRegistry.create("ClientReceiveMessageEvents.GAME_CANCELED");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowChat {
        boolean allowReceiveChatMessage(Object message, Object signedMessage, Object sender, Object params, Object receptionTimestamp);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowGame {
        boolean allowReceiveGameMessage(Object message, boolean overlay);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ModifyGame {
        Object modifyReceivedGameMessage(Object message, boolean overlay);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Chat {
        void onReceiveChatMessage(Object message, Object signedMessage, Object sender, Object params, Object receptionTimestamp);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Game {
        void onReceiveGameMessage(Object message, boolean overlay);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ChatCanceled {
        void onReceiveChatMessageCanceled(Object message, Object signedMessage, Object sender, Object params, Object receptionTimestamp);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface GameCanceled {
        void onReceiveGameMessageCanceled(Object message, boolean overlay);
    }
}
