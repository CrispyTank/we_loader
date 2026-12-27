package net.fabricmc.fabric.api.client.rendering.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class WorldRenderEvents {
    public static final Event<Object> START = null;
    public static final Event<Object> AFTER_SETUP = null;
    public static final Event<Object> BEFORE_ENTITIES = null;
    public static final Event<Object> AFTER_ENTITIES = null;
    public static final Event<Object> BEFORE_BLOCK_OUTLINE = null;
    public static final Event<Object> BLOCK_OUTLINE = null;
    public static final Event<Object> BEFORE_DEBUG_RENDER = null;
    public static final Event<Object> AFTER_TRANSLUCENT = null;
    public static final Event<Object> LAST = null;
    public static final Event<Object> END = null;
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Start {
        void onStart(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterSetup {
        void afterSetup(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeEntities {
        void beforeEntities(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterEntities {
        void afterEntities(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeBlockOutline {
        boolean beforeBlockOutline(Object context, Object hitResult);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BlockOutline {
        boolean onBlockOutline(Object worldRenderContext, Object blockOutlineContext);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface DebugRender {
        void beforeDebugRender(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterTranslucent {
        void afterTranslucent(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Last {
        void onLast(Object context);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface End {
        void onEnd(Object context);
    }
}
