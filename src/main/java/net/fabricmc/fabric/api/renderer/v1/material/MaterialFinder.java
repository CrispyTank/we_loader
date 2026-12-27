package net.fabricmc.fabric.api.renderer.v1.material;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.renderer.v1.material.MaterialFinder。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
@Deprecated
public interface MaterialFinder {
    Object blendMode(Object blendMode);
    Object disableColorIndex(boolean disable);
    Object emissive(boolean isEmissive);
    Object disableDiffuse(boolean disable);
    Object ambientOcclusion(TriState mode);
    Object glint(TriState mode);
    Object copyFrom(Object material);
    Object clear();
    Object find();
}
