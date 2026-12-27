package net.fabricmc.fabric.api.client.model.loading.v1;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class ModelModifier {
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface OnLoad {
        Object modifyModelOnLoad(Object model, Object context);
        Identifier id();
        Object getOrLoadModel(Identifier id);
        Object loader();
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface BeforeBake {
        Object modifyModelBeforeBake(Object model, Object context);
        Identifier id();
        Object textureGetter();
        Object settings();
        Object baker();
        Object loader();
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface AfterBake {
        Object modifyModelAfterBake(Object model, Object context);
        Identifier id();
        Object sourceModel();
        Object textureGetter();
        Object settings();
        Object baker();
        Object loader();
    }
}
