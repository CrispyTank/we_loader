package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.ModMetadata;
import net.fabricmc.loader.api.Version;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Fabric 元数据门面实现，包装内部 {@link io.weloader.mod.ModMetadata}。
 */
public final class FabricMetadata implements ModMetadata {

    private final io.weloader.mod.ModMetadata delegate;

    /**
     * @param delegate 内部元数据
     */
    public FabricMetadata(io.weloader.mod.ModMetadata delegate) {
        this.delegate = delegate;
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public Version getVersion() {
        return Version.of(delegate.getVersion());
    }

    @Override
    public List<String> getAuthors() {
        return split(delegate.getAuthors());
    }

    @Override
    public String getDescription() {
        return delegate.getDescription();
    }

    @Override
    public List<String> getContributors() {
        return split(delegate.getContributors());
    }

    @Override
    public List<String> getDepends() {
        Set<String> ids = delegate.getDepends().keySet();
        return new ArrayList<>(ids);
    }

    private static List<String> split(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ArrayList<>();
        }
        List<String> out = new ArrayList<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }
}
