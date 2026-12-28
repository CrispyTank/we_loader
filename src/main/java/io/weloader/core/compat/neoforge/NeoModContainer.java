package io.weloader.core.compat.neoforge;

import io.weloader.mod.ModContainer;
import net.neoforged.fml.ModInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * NeoForge 容器门面实现，包装内部 {@link ModContainer}。
 */
public final class NeoModContainer implements net.neoforged.fml.ModContainer {

    private final ModContainer delegate;
    private final Map<Class<?>, Object> extensions = new HashMap<>();
    private final List<Object> configs = new ArrayList<>();

    /**
     * @param delegate 内部容器
     */
    public NeoModContainer(ModContainer delegate) {
        this.delegate = delegate;
    }

    /**
     * @return 内部容器（兼容层上下文回查用，不对外承诺）
     */
    public ModContainer getDelegate() {
        return delegate;
    }

    @Override
    public String getModId() {
        return delegate.getMetadata().getId();
    }

    @Override
    public String getNamespace() {
        // 上游 namespace 与 modId 的精确差异待复核；当前与 modId 对齐
        return delegate.getMetadata().getId();
    }

    @Override
    public Object getCurrentState() {
        return delegate.getState();
    }

    @Override
    public ModInfo getModInfo() {
        return new NeoModInfo(delegate.getMetadata());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> getCustomExtension(Class<?> type) {
        return Optional.ofNullable((T) extensions.get(type));
    }

    @Override
    public void registerExtensionPoint(Class<?> type, Supplier<?> supplier) {
        if (type != null && supplier != null) {
            extensions.put(type, supplier.get());
        }
    }

    @Override
    public void addConfig(Object config) {
        if (config != null) {
            configs.add(config);
        }
    }

    @Override
    public void dispatchConfigEvent(Object event) {
        // 配置事件派发链路 BLOCKED-on-real-MC
    }

    @Override
    public boolean matches(Object mod) {
        return mod != null && mod.equals(delegate.getInstance());
    }

    @Override
    public Object getMod() {
        return delegate.getInstance();
    }
}
