package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.Version;

/**
 * Fabric 版本门面实现。
 */
public final class FabricVersion implements Version {

    private final String friendly;

    /**
     * @param friendly 可读版本串
     */
    public FabricVersion(String friendly) {
        this.friendly = friendly == null ? "1.0.0" : friendly;
    }

    @Override
    public String getFriendlyString() {
        return friendly;
    }
}
