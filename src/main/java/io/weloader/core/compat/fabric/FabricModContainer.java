package io.weloader.core.compat.fabric;

import io.weloader.mod.ModContainer;
import net.fabricmc.loader.api.ModMetadata;

/**
 * Fabric 容器门面实现，包装内部 {@link ModContainer}。
 */
public final class FabricModContainer implements net.fabricmc.loader.api.ModContainer {

    private final ModContainer delegate;

    /**
     * @param delegate 内部容器
     */
    public FabricModContainer(ModContainer delegate) {
        this.delegate = delegate;
    }

    @Override
    public ModMetadata getMetadata() {
        return new FabricMetadata(delegate.getMetadata());
    }
}
