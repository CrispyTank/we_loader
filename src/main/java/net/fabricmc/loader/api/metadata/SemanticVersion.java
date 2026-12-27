package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.util.version.VersionParsingException;

import java.util.ArrayList;
import java.util.List;

/**
 * 语义化版本号门面壳。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.version.SemanticVersion}。
 *
 * <p>B1 仅对象模型：保留组件列表、预发布/构建标识与通配符标志位；
 * 真实语义解析与比较待真实链路复核。</p>
 */
public final class SemanticVersion implements Version {

    /** 通配符组件标识。 */
    public static final String COMPONENT_WILDCARD = "*";

    private final List<Integer> components;
    private final String prereleaseKey;
    private final String buildKey;
    private final boolean wildcard;

    /**
     * @param components    数值组件列表
     * @param prereleaseKey 预发布标识
     * @param buildKey      构建标识
     * @param wildcard      是否含通配符
     */
    public SemanticVersion(List<Integer> components, String prereleaseKey, String buildKey, boolean wildcard) {
        this.components = components == null ? new ArrayList<>() : new ArrayList<>(components);
        this.prereleaseKey = prereleaseKey == null ? "" : prereleaseKey;
        this.buildKey = buildKey == null ? "" : buildKey;
        this.wildcard = wildcard;
    }

    @Override
    public String getFriendlyString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < components.size(); i++) {
            if (i > 0) {
                sb.append('.');
            }
            sb.append(components.get(i));
        }
        if (!prereleaseKey.isEmpty()) {
            sb.append('-').append(prereleaseKey);
        }
        if (!buildKey.isEmpty()) {
            sb.append('+').append(buildKey);
        }
        return sb.toString();
    }

    /**
     * @return 组件数量
     */
    public int getVersionComponentCount() {
        return components.size();
    }

    /**
     * @param index 组件下标
     * @return 组件值；越界返回 0
     */
    public int getVersionComponent(int index) {
        return index >= 0 && index < components.size() ? components.get(index) : 0;
    }

    /**
     * @return 预发布标识
     */
    public String getPrereleaseKey() {
        return prereleaseKey;
    }

    /**
     * @return 构建标识
     */
    public String getBuildKey() {
        return buildKey;
    }

    /**
     * @return 是否含通配符
     */
    public boolean hasWildcard() {
        return wildcard;
    }

    /**
     * 解析语义版本串。壳内不做拆分校验，返回单组件版本壳。
     *
     * @param version 版本串
     * @return 语义版本壳
     * @throws VersionParsingException 保留签名位；当前不抛出
     */
    public static SemanticVersion parse(String version) throws VersionParsingException {
        List<Integer> components = new ArrayList<>();
        components.add(0);
        return new SemanticVersion(components, "", "", false);
    }
}
