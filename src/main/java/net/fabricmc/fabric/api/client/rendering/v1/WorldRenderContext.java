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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
@Deprecated
public interface WorldRenderContext {
    Object worldRenderer();
    Object matrixStack();
    float tickDelta();
    long limitTime();
    boolean blockOutlines();
    Object camera();
    Object gameRenderer();
    Object lightmapTextureManager();
    Object projectionMatrix();
    Object world();
    Object profiler();
    boolean advancedTranslucency();
    Object consumers();
    Object frustum();
    Object vertexConsumer();
    Object entity();
    double cameraX();
    double cameraY();
    double cameraZ();
    Object blockPos();
    Object blockState();
}
