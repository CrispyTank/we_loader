package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

/**
 * 版本比较运算符。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.version.VersionComparisonOperator}。
 *
 * <p>自研兼容实现：运算符序列化标识与开闭区间语义保留；版本比较采用可读串
 * 字典序兜底，完整语义版本比较待复核。</p>
 */
public enum VersionComparisonOperator {

    /** {@code >=}。 */
    GREATER_EQUAL(">=", true, false),
    /** {@code <=}。 */
    LESS_EQUAL("<=", false, true),
    /** {@code >}。 */
    GREATER(">", true, false),
    /** {@code <}。 */
    LESS("<", false, true),
    /** {@code =}。 */
    EQUAL("=", true, true),
    /** {@code ~} 同次版本。 */
    TILDE("~", true, false),
    /** {@code ^} 同主版本。 */
    CARET("^", true, false);

    private final String serialized;
    private final boolean minInclusive;
    private final boolean maxInclusive;

    VersionComparisonOperator(String serialized, boolean minInclusive, boolean maxInclusive) {
        this.serialized = serialized;
        this.minInclusive = minInclusive;
        this.maxInclusive = maxInclusive;
    }

    /**
     * @return 序列化标识（{@code >=} 等）
     */
    public String getSerialized() {
        return serialized;
    }

    /**
     * @return 下界是否包含
     */
    public boolean isMinInclusive() {
        return minInclusive;
    }

    /**
     * @return 上界是否包含
     */
    public boolean isMaxInclusive() {
        return maxInclusive;
    }

    /**
     * 按运算符比较两个版本。
     *
     * @param a 参考版本
     * @param b 待比较版本
     * @return 比较结果
     */
    public boolean test(Version a, Version b) {
        if (a == null || b == null) {
            return false;
        }
        int cmp = a.compareTo(b);
        return switch (this) {
            case GREATER_EQUAL -> cmp >= 0;
            case LESS_EQUAL -> cmp <= 0;
            case GREATER -> cmp > 0;
            case LESS -> cmp < 0;
            case EQUAL -> cmp == 0;
            // ~ / ^ 在 B1 壳内按相等兜底，真实范围匹配待复核
            case TILDE, CARET -> cmp == 0;
        };
    }

    /**
     * 按序列化标识解析运算符。
     *
     * @param serialized 运算符串
     * @return 运算符；未知串返回 {@link #EQUAL}
     */
    public static VersionComparisonOperator parse(String serialized) {
        if (serialized == null) {
            return EQUAL;
        }
        for (VersionComparisonOperator op : values()) {
            if (op.serialized.equals(serialized)) {
                return op;
            }
        }
        return EQUAL;
    }
}
