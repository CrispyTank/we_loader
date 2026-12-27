package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.ModEntrypointContainer;

/**
 * Fabric 入口点容器实现。
 *
 * @param <T> 入口点实例类型
 */
public final class FabricEntrypointContainer<T> implements ModEntrypointContainer<T> {

    private final ModContainer modContainer;
    private final T entrypoint;

    /**
     * @param modContainer 容器门面
     * @param entrypoint   入口点实例
     */
    public FabricEntrypointContainer(ModContainer modContainer, T entrypoint) {
        this.modContainer = modContainer;
        this.entrypoint = entrypoint;
    }

    @Override
    public T getEntrypoint() {
        return entrypoint;
    }

    @Override
    public ModContainer getModContainer() {
        return modContainer;
    }
}
