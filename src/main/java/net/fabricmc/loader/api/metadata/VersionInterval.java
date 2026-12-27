package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

import java.util.Optional;

/**
 * 版本区间。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.version.VersionInterval}。
 *
 * <p>自研兼容对象模型：保留上下界与开闭标志位；区间组合（and/or/not）与
 * 通配符语义待 B1 用例落地后复核，当前壳内不做完整区间求值。</p>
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
     * @return 是否为语义化版本区间（壳内恒 false，真实判定待复核）
     */
    public boolean isSemantic() {
        return false;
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
