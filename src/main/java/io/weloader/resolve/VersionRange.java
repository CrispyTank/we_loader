package io.weloader.resolve;

import java.util.ArrayList;
import java.util.List;

/**
 * 手写极简语义化版本范围判定（零外部依赖）。
 *
 * <p>支持的表达式：</p>
 * <ul>
 *   <li>{@code "*"} 或空串：任意版本；</li>
 *   <li>精确版本：{@code 1.2.3}；</li>
 *   <li>{@code ^主版本兼容}：{@code ^1.2.3}（同主版本，不低于基线）；</li>
 *   <li>{@code ~次版本兼容}：{@code ~1.2.3}（同主、次版本，不低于基线）；</li>
 *   <li>比较符：{@code >=1.2.3}、{@code <=1.2.3}、{@code >1.2.3}、{@code <1.2.3}；</li>
 *   <li>闭/开区间：{@code [1.0.0,2.0.0]}、{@code (1.0.0,2.0.0)}，括号可混合；</li>
 *   <li>逗号分隔多条件 AND：{@code >=1.0.0, <2.0.0}。</li>
 * </ul>
 *
 * <p>版本按主/次/补丁分段做数值比较；预发布后缀（{@code -beta.1} 形式）在分段相等时
 * 按词法比较，正式发布版高于预发布版。无法解析的版本串记为不满足，并给出可读原因。</p>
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
        for (String constraint : splitAnd(range)) {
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
            if (c == ',' && depth == 0) {
                if (!current.toString().isBlank()) {
                    parts.add(current.toString().trim());
                }
                current.setLength(0);
            } else {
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
        return compare(actual, exact) == 0 ? null : "要求精确版本 " + exact.raw + "，实际 " + actual.raw;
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
        String[] parts = value.split("\\.");
        if (parts.length == 0 || parts.length > 3) {
            return null;
        }
        int[] seg = new int[3];
        for (int i = 0; i < 3; i++) {
            if (i < parts.length) {
                try {
                    seg[i] = Integer.parseInt(parts[i].trim());
                } catch (NumberFormatException e) {
                    return null;
                }
            } else {
                seg[i] = 0;
            }
        }
        return new Parsed(seg[0], seg[1], seg[2], pre, raw.trim());
    }

    /**
     * 比较两个解析后的版本。
     *
     * @param a 版本 a
     * @param b 版本 b
     * @return 负数 a&lt;b，0 相等，正数 a&gt;b
     */
    static int compare(Parsed a, Parsed b) {
        int cmp = Integer.compare(a.major, b.major);
        if (cmp != 0) {
            return cmp;
        }
        cmp = Integer.compare(a.minor, b.minor);
        if (cmp != 0) {
            return cmp;
        }
        cmp = Integer.compare(a.patch, b.patch);
        if (cmp != 0) {
            return cmp;
        }
        boolean aPre = !a.pre.isEmpty();
        boolean bPre = !b.pre.isEmpty();
        if (aPre == bPre) {
            return a.pre.compareTo(b.pre);
        }
        return aPre ? -1 : 1;
    }

    /** 解析后的版本段。 */
    static final class Parsed {
        private final int major;
        private final int minor;
        private final int patch;
        private final String pre;
        private final String raw;

        private Parsed(int major, int minor, int patch, String pre, String raw) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
            this.pre = pre;
            this.raw = raw;
        }
    }
}
