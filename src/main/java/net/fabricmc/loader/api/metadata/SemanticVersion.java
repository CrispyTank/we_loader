package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.util.version.VersionParsingException;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 语义化版本号门面。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.version.SemanticVersion}。
 *
 * <p>自研兼容实现：真实拆分数值组件、预发布/构建标识与通配符标志；比较按分段数值
 * 而非字典序。通配段（{@code *}/{@code x}）在相等比较中视为任意段。</p>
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
     * 解析语义版本串。
     *
     * @param version 版本串
     * @return 语义版本
     * @throws VersionParsingException 组件含不可解析的非数值/非通配符段时抛出
     */
    public static SemanticVersion parse(String version) throws VersionParsingException {
        if (version == null || version.isBlank()) {
            throw new VersionParsingException("版本串为空");
        }
        String value = version.trim();
        String buildKey = "";
        int plus = value.indexOf('+');
        if (plus >= 0) {
            buildKey = value.substring(plus + 1);
            value = value.substring(0, plus);
        }
        String prereleaseKey = "";
        int dash = value.indexOf('-');
        if (dash >= 0) {
            prereleaseKey = value.substring(dash + 1);
            value = value.substring(0, dash);
        }
        String[] parts = value.split("\\.");
        List<Integer> components = new ArrayList<>();
        boolean wildcard = false;
        for (String token : parts) {
            if (COMPONENT_WILDCARD.equals(token) || "x".equalsIgnoreCase(token) || "?".equals(token)) {
                wildcard = true;
                components.add(0);
            } else {
                try {
                    components.add(Integer.parseInt(token));
                } catch (NumberFormatException e) {
                    throw new VersionParsingException("版本组件无法解析: " + token, e);
                }
            }
        }
        return new SemanticVersion(components, prereleaseKey, buildKey, wildcard);
    }

    @Override
    public int compareTo(Version other) {
        if (!(other instanceof SemanticVersion otherSem)) {
            return Version.super.compareTo(other);
        }
        int len = Math.max(components.size(), otherSem.components.size());
        for (int i = 0; i < len; i++) {
            int cmp = Integer.compare(getVersionComponent(i), otherSem.getVersionComponent(i));
            if (cmp != 0) {
                return cmp;
            }
        }
        boolean aPre = !prereleaseKey.isEmpty();
        boolean bPre = !otherSem.prereleaseKey.isEmpty();
        if (aPre == bPre) {
            return comparePrerelease(prereleaseKey, otherSem.prereleaseKey);
        }
        return aPre ? -1 : 1;
    }

    /** 预发布标识点分 token 比较：数值 token 按大整数，其余按词法；前缀相等时短序列更小。 */
    private static int comparePrerelease(String a, String b) {
        if (a.equals(b)) {
            return 0;
        }
        String[] at = a.split("\\.");
        String[] bt = b.split("\\.");
        int n = Math.min(at.length, bt.length);
        for (int i = 0; i < n; i++) {
            int cmp = compareToken(at[i], bt[i]);
            if (cmp != 0) {
                return cmp;
            }
        }
        return Integer.compare(at.length, bt.length);
    }

    private static int compareToken(String x, String y) {
        boolean xNumeric = x.matches("\\d+");
        boolean yNumeric = y.matches("\\d+");
        if (xNumeric && yNumeric) {
            return new BigInteger(x).compareTo(new BigInteger(y));
        }
        // SemVer 2.0：纯数字标识优先级低于含字母/连字符的标识。
        if (xNumeric != yNumeric) {
            return xNumeric ? -1 : 1;
        }
        return x.compareTo(y);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SemanticVersion that)) {
            return false;
        }
        return Objects.equals(components, that.components)
                && Objects.equals(prereleaseKey, that.prereleaseKey)
                && Objects.equals(buildKey, that.buildKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(components, prereleaseKey, buildKey);
    }
}
