package io.weloader.resolve;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * 手写极简语义化版本范围判定（零外部依赖）。
 *
 * <p>支持的表达式：</p>
 * <ul>
 *   <li>{@code "*"} 或空串：任意版本；</li>
 *   <li>精确版本：{@code 1.2.3}；通配段：{@code 1.2.*}、{@code 1.2.x}（末段及之后任意）；</li>
 *   <li>{@code ^主版本兼容}：{@code ^1.2.3}（同主版本，不低于基线）；</li>
 *   <li>{@code ~次版本兼容}：{@code ~1.2.3}（同主、次版本，不低于基线）；</li>
 *   <li>比较符：{@code >=1.2.3}、{@code <=1.2.3}、{@code >1.2.3}、{@code <1.2.3}；</li>
 *   <li>闭/开区间：{@code [1.0.0,2.0.0]}、{@code (1.0.0,2.0.0)}，括号可混合；</li>
 *   <li>逗号/空白分隔多条件 AND：{@code >=1.0.0, <2.0.0}；</li>
 *   <li>{@code ||} 分隔 OR 备选：{@code 1.2.* || 2.*}，任一备选内的 AND 条件全部满足即命中。</li>
 * </ul>
 *
 * <p>版本按主/次/补丁分段做数值比较；预发布后缀（{@code -beta.1} 形式）在分段相等时
 * 按点分 token 比较（数值 token 按数值、其余按词法），正式发布版高于预发布版。
 * 无法解析的版本串记为不满足，并给出可读原因。</p>
 *
 * <p>边界细则（与 SemVer 2.0.0 对齐）：</p>
 * <ul>
 *   <li>构建元数据 {@code +<build>} 按 SemVer 不参与版本优先级比较，解析时剥离后忽略；
 *       同版本带不同构建标识视为相等；</li>
 *   <li>预发布数值 token 按数值比较（前导零归一为数值，如 {@code 01} 与 {@code 1} 相等），
 *       超长数值按大整数比较，不回落词法；</li>
 *   <li>通配段只允许出现在尾部：通配段之后再写固定段（如 {@code 1.*.3}）视为非法谓词；</li>
 *   <li>OR 备选以 {@code ||} 连接，每个备选内部再按 AND/区间/比较符判定。</li>
 * </ul>
 */
public final class VersionRange {

    private VersionRange() {
    }

    /**
     * 判定版本是否满足范围。
     *
     * @param range   范围表达式
     * @param version 实际版本
     * @return 满足返回 true
     */
    public static boolean matches(String range, String version) {
        return explain(range, version) == null;
    }

    /**
     * 解释不满足原因；满足时返回 {@code null}。
     *
     * @param range   范围表达式
     * @param version 实际版本
     * @return 不满足的可读原因；满足返回 null
     */
    public static String explain(String range, String version) {
        if (range == null || range.isBlank() || "*".equals(range.trim())) {
            return null;
        }
        Parsed actual = parse(version);
        if (actual == null) {
            return "版本串无法解析: " + version;
        }
        String lastReason = null;
        for (String alternative : splitOr(range)) {
            String reason = explainAnd(alternative.trim(), actual);
            if (reason == null) {
                return null;
            }
            lastReason = reason;
        }
        return lastReason;
    }

    /**
     * 按 OR 备选拆分：{@code ||} 分隔；单个 {@code |} 不作为分隔符，避免误伤版本串。
     */
    private static List<String> splitOr(String range) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < range.length(); i++) {
            char c = range.charAt(i);
            if (c == '|' && i + 1 < range.length() && range.charAt(i + 1) == '|') {
                out.add(current.toString().trim());
                current.setLength(0);
                i++;
            } else {
                current.append(c);
            }
        }
        if (!current.toString().isBlank()) {
            out.add(current.toString().trim());
        }
        return out;
    }

    private static String explainAnd(String andGroup, Parsed actual) {
        for (String constraint : splitAnd(andGroup)) {
            String reason = explainConstraint(constraint.trim(), actual);
            if (reason != null) {
                return reason;
            }
        }
        return null;
    }

    private static List<String> splitAnd(String range) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (int i = 0; i < range.length(); i++) {
            char c = range.charAt(i);
            if (c == '[' || c == '(') {
                depth++;
            } else if (c == ']' || c == ')') {
                depth--;
            }
            // AND 分隔支持逗号与空白（Fabric 谓词串以空格分隔，本层归一）；区间括号内逗号不拆分
            if (((c == ',' && depth == 0) || (Character.isWhitespace(c) && depth == 0))
                    && current.length() > 0) {
                if (!current.toString().isBlank()) {
                    parts.add(current.toString().trim());
                }
                current.setLength(0);
            } else if (!Character.isWhitespace(c) || depth > 0) {
                current.append(c);
            }
        }
        if (!current.toString().isBlank()) {
            parts.add(current.toString().trim());
        }
        return parts;
    }

    private static String explainConstraint(String constraint, Parsed actual) {
        if (constraint.startsWith("[") || constraint.startsWith("(")) {
            return explainInterval(constraint, actual);
        }
        if (constraint.startsWith("^")) {
            Parsed base = parse(constraint.substring(1));
            if (base == null) {
                return "范围基线无法解析: " + constraint;
            }
            if (actual.major != base.major) {
                return "主版本不匹配: 要求 ^" + base.raw + "，实际 " + actual.raw;
            }
            if (compare(actual, base) < 0) {
                return "版本低于基线: 要求 ^" + base.raw + "，实际 " + actual.raw;
            }
            return null;
        }
        if (constraint.startsWith("~")) {
            Parsed base = parse(constraint.substring(1));
            if (base == null) {
                return "范围基线无法解析: " + constraint;
            }
            if (actual.major != base.major || actual.minor != base.minor) {
                return "次版本不匹配: 要求 ~" + base.raw + "，实际 " + actual.raw;
            }
            if (compare(actual, base) < 0) {
                return "版本低于基线: 要求 ~" + base.raw + "，实际 " + actual.raw;
            }
            return null;
        }
        for (String op : new String[]{">=", "<=", ">", "<"}) {
            if (constraint.startsWith(op)) {
                Parsed base = parse(constraint.substring(op.length()));
                if (base == null) {
                    return "范围基线无法解析: " + constraint;
                }
                int cmp = compare(actual, base);
                boolean ok = switch (op) {
                    case ">=" -> cmp >= 0;
                    case "<=" -> cmp <= 0;
                    case ">" -> cmp > 0;
                    default -> cmp < 0;
                };
                return ok ? null : "版本不满足 " + op + " " + base.raw + "，实际 " + actual.raw;
            }
        }
        Parsed exact = parse(constraint);
        if (exact == null) {
            return "范围表达式无法解析: " + constraint;
        }
        if (exact.malformedWildcard()) {
            return "通配段后不得再写固定段（互嵌通配非法）: " + constraint;
        }
        return matchesExact(actual, exact) ? null
                : "要求精确版本 " + exact.raw + "，实际 " + actual.raw;
    }

    private static String explainInterval(String constraint, Parsed actual) {
        if (constraint.length() < 2) {
            return "区间表达式无法解析: " + constraint;
        }
        char left = constraint.charAt(0);
        char right = constraint.charAt(constraint.length() - 1);
        if (left != '[' && left != '(' || right != ']' && right != ')') {
            return "区间括号不配对: " + constraint;
        }
        String inner = constraint.substring(1, constraint.length() - 1);
        String[] bounds = inner.split(",");
        if (bounds.length != 2) {
            return "区间必须包含上下界: " + constraint;
        }
        Parsed low = parse(bounds[0].trim());
        Parsed high = parse(bounds[1].trim());
        if (low == null || high == null) {
            return "区间边界无法解析: " + constraint;
        }
        int lowCmp = compare(actual, low);
        int highCmp = compare(actual, high);
        boolean lowOk = left == '[' ? lowCmp >= 0 : lowCmp > 0;
        boolean highOk = right == ']' ? highCmp <= 0 : highCmp < 0;
        return lowOk && highOk ? null
                : "版本不在区间 " + constraint + " 内，实际 " + actual.raw;
    }

    /**
     * 解析语义化版本；无法解析返回 {@code null}。
     *
     * @param raw 版本串
     * @return 解析结果
     */
    static Parsed parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        String pre = "";
        int dash = value.indexOf('-');
        if (dash >= 0) {
            pre = value.substring(dash + 1);
            value = value.substring(0, dash);
        }
        int plus = value.indexOf('+');
        if (plus >= 0) {
            value = value.substring(0, plus);
        }
        String[] parts = value.split("\\.");
        if (parts.length == 0 || parts.length > 3) {
            return null;
        }
        int[] seg = new int[3];
        boolean[] wild = new boolean[3];
        boolean hasWildcard = false;
        boolean malformedWildcard = false;
        for (int i = 0; i < 3; i++) {
            if (i < parts.length) {
                String token = parts[i].trim();
                if ("*".equals(token) || "x".equalsIgnoreCase(token) || "?".equals(token)) {
                    wild[i] = true;
                    seg[i] = -1;
                    hasWildcard = true;
                } else {
                    if (hasWildcard) {
                        // 通配段之后再写固定段：互嵌通配，非法谓词
                        malformedWildcard = true;
                    }
                    try {
                        seg[i] = Integer.parseInt(token);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                }
            } else {
                seg[i] = 0;
            }
            // 通配段之后的段同样视为通配
            if (hasWildcard && i > 0 && wild[i - 1]) {
                wild[i] = true;
                seg[i] = -1;
            }
        }
        return new Parsed(seg[0], seg[1], seg[2], wild, pre, raw.trim(), hasWildcard, malformedWildcard);
    }

    /**
     * 精确（含通配段）匹配：通配段任意，非通配段数值相等。
     *
     * @param actual 实际版本
     * @param exact  基线版本（可含通配段）
     * @return 匹配返回 true
     */
    static boolean matchesExact(Parsed actual, Parsed exact) {
        for (int i = 0; i < 3; i++) {
            if (exact.wild[i]) {
                continue;
            }
            if (actual.wild[i] || actual.seg(i) != exact.seg(i)) {
                return false;
            }
        }
        if (!exact.pre.isEmpty() && comparePrerelease(actual.pre, exact.pre) != 0) {
            return false;
        }
        return true;
    }

    /**
     * 比较两个解析后的版本。
     *
     * @param a 版本 a
     * @param b 版本 b
     * @return 负数 a&lt;b，0 相等，正数 a&gt;b
     */
    static int compare(Parsed a, Parsed b) {
        for (int i = 0; i < 3; i++) {
            int cmp = Integer.compare(a.seg(i), b.seg(i));
            if (cmp != 0) {
                return cmp;
            }
        }
        boolean aPre = !a.pre.isEmpty();
        boolean bPre = !b.pre.isEmpty();
        if (aPre == bPre) {
            return comparePrerelease(a.pre, b.pre);
        }
        return aPre ? -1 : 1;
    }

    /**
     * 预发布标识点分 token 比较：数值 token 按数值，其余按词法；前缀相等时短序列更小。
     */
    private static int comparePrerelease(String a, String b) {
        if (a.equals(b)) {
            return 0;
        }
        String[] at = a.split("\\.");
        String[] bt = b.split("\\.");
        int n = Math.min(at.length, bt.length);
        for (int i = 0; i < n; i++) {
            int cmp = comparePrereleaseToken(at[i], bt[i]);
            if (cmp != 0) {
                return cmp;
            }
        }
        return Integer.compare(at.length, bt.length);
    }

    private static int comparePrereleaseToken(String x, String y) {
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

    /** 解析后的版本段。 */
    static final class Parsed {
        private final int major;
        private final int minor;
        private final int patch;
        private final boolean[] wild;
        private final String pre;
        private final String raw;
        private final boolean hasWildcard;
        private final boolean malformedWildcard;

        private Parsed(int major, int minor, int patch, boolean[] wild, String pre,
                       String raw, boolean hasWildcard, boolean malformedWildcard) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
            this.wild = wild;
            this.pre = pre;
            this.raw = raw;
            this.hasWildcard = hasWildcard;
            this.malformedWildcard = malformedWildcard;
        }

        int seg(int i) {
            return switch (i) {
                case 0 -> major;
                case 1 -> minor;
                default -> patch;
            };
        }

        /**
         * @return 是否含通配段
         */
        public boolean hasWildcard() {
            return hasWildcard;
        }

        /**
         * @return 通配段后再写固定段（互嵌通配），谓词非法
         */
        public boolean malformedWildcard() {
            return malformedWildcard;
        }
    }
}
