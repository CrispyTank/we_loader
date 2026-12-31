package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.ModOrigin;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Fabric 容器门面实现，包装内部 {@link io.weloader.mod.ModContainer}。
 */
public final class FabricModContainer implements ModContainer {

    private final io.weloader.mod.ModContainer delegate;

    /**
     * @param delegate 内部容器
     */
    public FabricModContainer(io.weloader.mod.ModContainer delegate) {
        this.delegate = delegate;
    }

    @Override
    public ModMetadata getMetadata() {
        return new FabricMetadata(delegate.getMetadata());
    }

    @Override
    public List<Path> getRootPaths() {
        Path source = delegate.getSource();
        return source == null ? List.of() : List.of(source);
    }

    @Override
    public Optional<Path> findPath(String file) {
        if (file == null || file.isBlank()) {
            return Optional.empty();
        }
        Path source = delegate.getSource();
        if (source == null) {
            return Optional.empty();
        }
        Path resolved = source.resolve(file.replace('/', java.io.File.separatorChar));
        return Optional.of(resolved);
    }

    @Override
    public ModOrigin getOrigin() {
        Path source = delegate.getSource();
        if (source == null) {
            return new FabricOrigin(ModOrigin.Kind.UNKNOWN, List.of(), null, null);
        }
        return new FabricOrigin(ModOrigin.Kind.PATH, List.of(source), null, null);
    }

    @Override
    public Optional<ModContainer> getContainingMod() {
        // 嵌套 JAR 父模组：当前加载器链路未建模，返回空（B2 接缝）
        return Optional.empty();
    }

    @Override
    public Collection<ModContainer> getContainedMods() {
        return new ArrayList<>();
    }

    /**
     * 内部持有委托容器，供同包门面（如入口容器）复用。
     *
     * @return 内部容器
     */
    public io.weloader.mod.ModContainer getDelegate() {
        return delegate;
    }
}
