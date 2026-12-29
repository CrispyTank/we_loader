package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * 模组依赖条目。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.ModDependency}。
 *
 * <p>自研兼容实现：保留依赖类型、模组 id、谓词与区间访问位；真实版本匹配
 * 以内部 {@code VersionRange} 为准，B1 壳不做阻断判定。</p>
 */
public final class ModDependency {

    /**
     * 依赖类型。对应上游 {@code ModDependency.Kind}。
     */
    public enum Kind {

        /** 必需依赖。 */
        DEPENDS("depends", true, false),
        /** 推荐依赖。 */
        RECOMMENDS("recommends", true, true),
        /** 建议依赖。 */
        SUGGESTS("suggests", true, true),
        /** 冲突依赖。 */
        CONFLICTS("conflicts", false, false),
        /** 破坏依赖。 */
        BREAKS("breaks", false, false);

        private final String key;
        private final boolean positive;
        private final boolean soft;

        Kind(String key, boolean positive, boolean soft) {
            this.key = key;
            this.positive = positive;
            this.soft = soft;
        }

        /**
         * @return 上游 JSON 键名
         */
        public String getKey() {
            return key;
        }

        /**
         * @return 是否正向依赖（需要/推荐/建议）
         */
        public boolean isPositive() {
            return positive;
        }

        /**
         * @return 是否软依赖（不阻断加载）
         */
        public boolean isSoft() {
            return soft;
        }

        /**
         * 按 JSON 键名解析类型。
         *
         * @param key 键名
         * @return 依赖类型；未知返回 {@link #DEPENDS}
         */
        public static Kind parse(String key) {
            if (key == null) {
                return DEPENDS;
            }
            for (Kind k : values()) {
                if (k.key.equalsIgnoreCase(key)) {
                    return k;
                }
            }
            return DEPENDS;
        }
    }

    private final Kind kind;
    private final String modId;
    private final List<VersionPredicate> requirements;
    private final List<VersionInterval> intervals;

    /**
     * @param kind         依赖类型
     * @param modId        依赖模组 id
     * @param requirements 版本谓词
     * @param intervals    版本区间
     */
    public ModDependency(Kind kind, String modId, Collection<VersionPredicate> requirements,
                         Collection<VersionInterval> intervals) {
        this.kind = kind == null ? Kind.DEPENDS : kind;
        this.modId = modId == null ? "" : modId;
        this.requirements = requirements == null ? Collections.emptyList() : List.copyOf(requirements);
        this.intervals = intervals == null ? Collections.emptyList() : List.copyOf(intervals);
    }

    /**
     * @return 依赖类型
     */
    public Kind getKind() {
        return kind;
    }

    /**
     * @return 依赖模组 id
     */
    public String getModId() {
        return modId;
    }

    /**
     * @param version 待匹配版本
     * @return 版本满足任一版本谓词即通过（OR 备选，对齐上游 ModDependencyImpl#matches）；
     *         谓词与区间均为空时视为任意版本
     */
    public boolean matches(Version version) {
        if (requirements.isEmpty() && intervals.isEmpty()) {
            return true;
        }
        for (VersionPredicate predicate : requirements) {
            if (predicate.test(version)) {
                return true;
            }
        }
        for (VersionInterval interval : intervals) {
            if (interval.matches(version)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return 版本谓词集合
     */
    public Collection<VersionPredicate> getVersionRequirements() {
        return requirements;
    }

    /**
     * @return 版本区间集合
     */
    public Collection<VersionInterval> getVersionIntervals() {
        return intervals;
    }
}
