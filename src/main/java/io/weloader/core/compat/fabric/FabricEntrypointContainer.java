package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.EntrypointContainer;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.ModEntrypointContainer;

/**
 * Fabric 入口点容器实现。
 *
 * @param <T> 入口点实例类型
 */
public final class FabricEntrypointContainer<T> implements EntrypointContainer<T>, ModEntrypointContainer<T> {

    private final ModContainer modContainer;
    private final T entrypoint;
    private final String definition;

    /**
     * @param modContainer 容器门面
     * @param entrypoint   入口点实例
     * @param definition   上游原始 entrypoint 声明串
     */
    public FabricEntrypointContainer(ModContainer modContainer, T entrypoint, String definition) {
        this.modContainer = modContainer;
        this.entrypoint = entrypoint;
        this.definition = definition == null ? "" : definition;
    }

    @Override
    public T getEntrypoint() {
        return entrypoint;
    }

    @Override
    public ModContainer getProvider() {
        return modContainer;
    }

    @Override
    public String getDefinition() {
        return definition;
    }

    @Override
    public ModContainer getModContainer() {
        return modContainer;
    }
}
