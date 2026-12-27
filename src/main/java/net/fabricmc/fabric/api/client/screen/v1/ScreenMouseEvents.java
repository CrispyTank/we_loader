package net.fabricmc.fabric.api.client.screen.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ScreenMouseEvents {
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowMouseClick {
        boolean allowMouseClick(Object screen, double mouseX, double mouseY, int button);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeMouseClick {
        void beforeMouseClick(Object screen, double mouseX, double mouseY, int button);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterMouseClick {
        void afterMouseClick(Object screen, double mouseX, double mouseY, int button);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowMouseRelease {
        boolean allowMouseRelease(Object screen, double mouseX, double mouseY, int button);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeMouseRelease {
        void beforeMouseRelease(Object screen, double mouseX, double mouseY, int button);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterMouseRelease {
        void afterMouseRelease(Object screen, double mouseX, double mouseY, int button);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AllowMouseScroll {
        boolean allowMouseScroll(Object screen, double mouseX, double mouseY, double horizontalAmount, double verticalAmount);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeMouseScroll {
        void beforeMouseScroll(Object screen, double mouseX, double mouseY, double horizontalAmount, double verticalAmount);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterMouseScroll {
        void afterMouseScroll(Object screen, double mouseX, double mouseY, double horizontalAmount, double verticalAmount);
    }
}
