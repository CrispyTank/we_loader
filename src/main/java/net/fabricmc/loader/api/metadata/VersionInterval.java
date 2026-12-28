package net.fabricmc.loader.api.metadata;

import io.weloader.resolve.VersionRange;
import net.fabricmc.loader.api.Version;

import java.util.Optional;

/**
 * 版本区间。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.version.VersionInterval}。
 *
 * <p>自研兼容对象模型：保留上下界与开闭标志位；区间匹配委托内部 {@link VersionRange}
 * 按开闭边界判定。区间组合（and/or/not）待真实链路复核。</p>
 */
public final class VersionInterval {

    /** 无限区间（上下界均无）。 */
    public static final VersionInterval INFINITE = new VersionInterval(null, true, null, true);

    private final Version min;
    private final boolean minInclusive;
    private final Version max;
    private final boolean maxInclusive;

    /**
     * @param min          下界版本，null 表示无下界
     * @param minInclusive 下界是否包含
     * @param max          上界版本，null 表示无上界
     * @param maxInclusive 上界是否包含
     */
    public VersionInterval(Version min, boolean minInclusive, Version max, boolean maxInclusive) {
        this.min = min;
        this.minInclusive = minInclusive;
        this.max = max;
        this.maxInclusive = maxInclusive;
    }

    /**
     * @return 是否为语义化版本区间（上下界可解析即视为语义化）
     */
    public boolean isSemantic() {
        return (min == null || VersionRange.matches("*", min.getFriendlyString()))
                && (max == null || VersionRange.matches("*", max.getFriendlyString()));
    }

    /**
     * 判定版本是否落在区间内，委托 {@link VersionRange} 开闭边界判定。
     *
     * @param version 待判定版本
     * @return 满足返回 true
     */
    public boolean matches(Version version) {
        if (version == null) {
            return false;
        }
        String target = version.getFriendlyString();
        if (min != null) {
            String op = minInclusive ? ">=" : ">";
            if (!VersionRange.matches(op + min.getFriendlyString(), target)) {
                return false;
            }
        }
        if (max != null) {
            String op = maxInclusive ? "<=" : "<";
            return VersionRange.matches(op + max.getFriendlyString(), target);
        }
        return true;
    }

    /**
     * @return 下界，无下界返回空
     */
    public Optional<Version> getMin() {
        return Optional.ofNullable(min);
    }

    /**
     * @return 下界是否包含
     */
    public boolean isMinInclusive() {
        return minInclusive;
    }

    /**
     * @return 上界，无上界返回空
     */
    public Optional<Version> getMax() {
        return Optional.ofNullable(max);
    }

    /**
     * @return 上界是否包含
     */
    public boolean isMaxInclusive() {
        return maxInclusive;
    }

    @Override
    public String toString() {
        return "VersionInterval{min=" + min + ", minInclusive=" + minInclusive
                + ", max=" + max + ", maxInclusive=" + maxInclusive + "}";
    }
}
