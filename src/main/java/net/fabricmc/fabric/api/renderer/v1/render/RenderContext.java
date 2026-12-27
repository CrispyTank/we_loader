package net.fabricmc.fabric.api.renderer.v1.render;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.renderer.v1.render.RenderContext。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
@Deprecated
public interface RenderContext {
    Object getEmitter();
    void pushTransform(Object transform);
    void popTransform();
    boolean transform(Object quad);
    Object bakedModelConsumer();
    void accept(Object model);
    void accept(Object model, Object state);
}
