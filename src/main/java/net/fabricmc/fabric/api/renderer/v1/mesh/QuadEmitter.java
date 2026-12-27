package net.fabricmc.fabric.api.renderer.v1.mesh;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
@Deprecated
public interface QuadEmitter {
    Object pos(int vertexIndex, float x, float y, float z);
    Object color(int vertexIndex, int color);
    Object uv(int vertexIndex, float u, float v);
    Object spriteBake(Object sprite, int bakeFlags);
    Object lightmap(int vertexIndex, int lightmap);
    Object normal(int vertexIndex, float x, float y, float z);
    Object cullFace(Object face);
    Object nominalFace(Object face);
    Object material(Object material);
    Object colorIndex(int colorIndex);
    Object tag(int tag);
    Object copyFrom(Object quad);
    Object fromVanilla(Object quadData, int startIndex);
    Object fromVanilla(Object quad, Object material, Object cullFace);
    Object emit();
}
