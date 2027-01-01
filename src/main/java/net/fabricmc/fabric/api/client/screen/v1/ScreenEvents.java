package net.fabricmc.fabric.api.client.screen.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.screen.v1.ScreenEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ScreenEvents {
    public static final Event<Object> BEFORE_INIT = FabricEventRegistry.create("ScreenEvents.BEFORE_INIT");
    public static final Event<Object> AFTER_INIT = FabricEventRegistry.create("ScreenEvents.AFTER_INIT");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeInit {
        void beforeInit(Object client, Object screen, int scaledWidth, int scaledHeight);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterInit {
        void afterInit(Object client, Object screen, int scaledWidth, int scaledHeight);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Remove {
        void onRemove(Object screen);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeRender {
        void beforeRender(Object screen, Object drawContext, int mouseX, int mouseY, float tickDelta);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterRender {
        void afterRender(Object screen, Object drawContext, int mouseX, int mouseY, float tickDelta);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeTick {
        void beforeTick(Object screen);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterTick {
        void afterTick(Object screen);
    }
}
