package io.weloader.core.compat.neoforge;

import io.weloader.mod.ModContainer;
import net.neoforged.fml.ModInfo;

/**
 * NeoForge 容器门面实现，包装内部 {@link ModContainer}。
 */
public final class NeoModContainer implements net.neoforged.fml.ModContainer {

    private final ModContainer delegate;

    /**
     * @param delegate 内部容器
     */
    public NeoModContainer(ModContainer delegate) {
        this.delegate = delegate;
    }

    @Override
    public String getModId() {
        return delegate.getMetadata().getId();
    }

    @Override
    public ModInfo getModInfo() {
        return new NeoModInfo(delegate.getMetadata());
    }
}
