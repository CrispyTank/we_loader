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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.renderer.v1.mesh.QuadView。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
@Deprecated
public interface QuadView {
    float x(int vertexIndex);
    float y(int vertexIndex);
    float z(int vertexIndex);
    float posByIndex(int vertexIndex, int coordinateIndex);
    Object copyPos(int vertexIndex, Object target);
    int color(int vertexIndex);
    float u(int vertexIndex);
    float v(int vertexIndex);
    Object copyUv(int vertexIndex, Object target);
    int lightmap(int vertexIndex);
    boolean hasNormal(int vertexIndex);
    float normalX(int vertexIndex);
    float normalY(int vertexIndex);
    float normalZ(int vertexIndex);
    Object copyNormal(int vertexIndex, Object target);
    Object cullFace();
    Object lightFace();
    Object nominalFace();
    Object faceNormal();
    Object material();
    int colorIndex();
    int tag();
    void toVanilla(Object target, int targetIndex);
    Object toBakedQuad(Object arg0);
}
