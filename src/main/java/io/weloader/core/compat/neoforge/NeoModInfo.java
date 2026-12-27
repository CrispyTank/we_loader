package io.weloader.core.compat.neoforge;

import io.weloader.mod.ModMetadata;
import net.neoforged.fml.ModInfo;

/**
 * NeoForge 模组信息实现，包装内部 {@link ModMetadata}。
 */
public final class NeoModInfo implements ModInfo {

    private final ModMetadata delegate;

    /**
     * @param delegate 内部元数据
     */
    public NeoModInfo(ModMetadata delegate) {
        this.delegate = delegate;
    }

    @Override
    public String getModId() {
        return delegate.getId();
    }

    @Override
    public String getDisplayName() {
        return delegate.getName();
    }

    @Override
    public String getVersionString() {
        return delegate.getVersion();
    }
}
