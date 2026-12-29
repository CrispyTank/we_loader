package io.weloader.core.compat.neoforge;

import io.weloader.mod.ModMetadata;
import net.neoforged.fml.ModInfo;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModLanguageLoader;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.locating.ForgeFeature;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * NeoForge 模组信息实现，包装内部 {@link ModMetadata}。
 *
 * <p>取不到的上游字段返回安全默认值；文件信息 / 语言适配器 / 特性绑定等真实发现链路
 * 接入前为占位（BLOCKED-on-real-MC）。</p>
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
    public IModFileInfo getOwningFile() {
        return null;
    }

    @Override
    public IModLanguageLoader getLoader() {
        return null;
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
    public String getDescription() {
        return delegate.getDescription();
    }

    @Override
    public Object getVersion() {
        return delegate.getVersion();
    }

    @Override
    public List<? extends ModVersion> getDependencies() {
        return new ArrayList<>();
    }

    @Override
    public List<ForgeFeature.Bound> getForgeFeatures() {
        return new ArrayList<>();
    }

    @Override
    public String getNamespace() {
        return delegate.getId();
    }

    @Override
    public Map<String, Object> getModProperties() {
        return delegate.getCustomValues();
    }

    @Override
    public Optional<URL> getUpdateURL() {
        return parseUrl(delegate.getUpdateJsonUrl());
    }

    @Override
    public Optional<URL> getModURL() {
        return Optional.empty();
    }

    @Override
    public Optional<String> getLogoFile() {
        return Optional.ofNullable(delegate.getIconPath());
    }

    @Override
    public boolean getLogoBlur() {
        return false;
    }

    @Override
    public IConfigurable getConfig() {
        return null;
    }

    @Override
    public String getVersionString() {
        return delegate.getVersion();
    }

    private static Optional<URL> parseUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new URL(raw));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
