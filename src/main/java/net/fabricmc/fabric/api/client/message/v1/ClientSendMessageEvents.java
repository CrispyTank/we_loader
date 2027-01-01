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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ClientSendMessageEvents {
    public static final Event<Object> ALLOW_CHAT = FabricEventRegistry.create("ClientSendMessageEvents.ALLOW_CHAT");
    public static final Event<Object> ALLOW_COMMAND = FabricEventRegistry.create("ClientSendMessageEvents.ALLOW_COMMAND");
    public static final Event<Object> MODIFY_CHAT = FabricEventRegistry.create("ClientSendMessageEvents.MODIFY_CHAT");
    public static final Event<Object> MODIFY_COMMAND = FabricEventRegistry.create("ClientSendMessageEvents.MODIFY_COMMAND");
    public static final Event<Object> CHAT = FabricEventRegistry.create("ClientSendMessageEvents.CHAT");
    public static final Event<Object> COMMAND = FabricEventRegistry.create("ClientSendMessageEvents.COMMAND");
    public static final Event<Object> CHAT_CANCELED = FabricEventRegistry.create("ClientSendMessageEvents.CHAT_CANCELED");
    public static final Event<Object> COMMAND_CANCELED = FabricEventRegistry.create("ClientSendMessageEvents.COMMAND_CANCELED");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowChat {
        boolean allowSendChatMessage(String message);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowCommand {
        boolean allowSendCommandMessage(String command);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ModifyChat {
        String modifySendChatMessage(String message);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ModifyCommand {
        String modifySendCommandMessage(String command);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Chat {
        void onSendChatMessage(String message);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Command {
        void onSendCommandMessage(String command);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface ChatCanceled {
        void onSendChatMessageCanceled(String message);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface CommandCanceled {
        void onSendCommandMessageCanceled(String command);
    }
}
