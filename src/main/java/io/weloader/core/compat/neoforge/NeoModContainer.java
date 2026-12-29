package io.weloader.core.compat.neoforge;

import io.weloader.mod.ModContainer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.IExtensionPoint;
import net.neoforged.fml.ModInfo;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.IModBusEvent;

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
    private final Map<Class<? extends IExtensionPoint>, Object> extensions = new HashMap<>();
    private final List<ModConfig> configs = new ArrayList<>();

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
    public ModInfo getModInfo() {
        return new NeoModInfo(delegate.getMetadata());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends IExtensionPoint> Optional<T> getCustomExtension(Class<T> point) {
        return Optional.ofNullable((T) extensions.get(point));
    }

    @Override
    public <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, T extension) {
        if (point != null) {
            extensions.put(point, extension);
        }
    }

    @Override
    public <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, Supplier<T> supplier) {
        if (point != null && supplier != null) {
            extensions.put(point, supplier.get());
        }
    }

    @Override
    public void registerConfig(ModConfig.Type type, IConfigSpec spec) {
        registerConfig(type, spec, null);
    }

    @Override
    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        if (spec == null || spec.isEmpty()) {
            return;
        }
        configs.add(new ModConfig(type, spec, this, fileName));
    }

    @Override
    public IEventBus getEventBus() {
        return NeoBusRegistry.activeBus();
    }

    @Override
    public <T extends Event & IModBusEvent> void acceptEvent(T e) {
        IEventBus bus = getEventBus();
        if (bus != null) {
            bus.post(e);
        }
    }

    @Override
    public <T extends Event & IModBusEvent> void acceptEvent(EventPriority phase, T e) {
        IEventBus bus = getEventBus();
        if (bus != null) {
            bus.post(phase, e);
        }
    }

    // ---- 遗留别名（旧 1.20.1 包装层使用） ----

    @Override
    public Object getCurrentState() {
        return delegate.getState();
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
