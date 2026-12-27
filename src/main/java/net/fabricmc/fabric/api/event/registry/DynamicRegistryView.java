package net.fabricmc.fabric.api.event.registry;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.event.registry.DynamicRegistryView。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public interface DynamicRegistryView {
    Object asDynamicRegistryManager();
    Object stream();
    Optional getOptional(Object registryRef);
    void registerEntryAdded(Object registryRef, Object callback);
    void registerEntryRemoved(Object registryRef, Object callback);
}
