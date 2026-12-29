package net.fabricmc.loader.api.metadata;

import io.weloader.resolve.VersionRange;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.util.version.VersionParsingException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * 版本谓词。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.version.VersionPredicate}。
 *
 * <p>自研兼容实现：谓词表达式解析后委托内部 {@link VersionRange} 做真实语义匹配
 * （区间开合、通配段、{@code ^}/{@code ~}、比较符、集合 AND）；{@link PredicateTerm}
 * 与 {@link VersionInterval} 保留结构访问位。</p>
 */
public final class VersionPredicate implements Predicate<Version> {

    /**
     * 单个谓词项：运算符 + 参考版本。
     *
     * @param operator 比较运算符
     * @param version  参考版本
     */
    public record PredicateTerm(VersionComparisonOperator operator, Version version) {
    }

    private final List<PredicateTerm> terms;
    private final VersionInterval interval;
    private final String expression;

    /**
     * @param terms    谓词项列表
     * @param interval 对应区间
     */
    public VersionPredicate(Collection<PredicateTerm> terms, VersionInterval interval) {
        this(terms, interval, null);
    }

    private VersionPredicate(Collection<PredicateTerm> terms, VersionInterval interval, String expression) {
        this.terms = terms == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(terms));
        this.interval = interval == null ? VersionInterval.INFINITE : interval;
        this.expression = expression == null ? "*" : expression;
    }

    /**
     * @return 谓词项集合
     */
    public Collection<PredicateTerm> getTerms() {
        return terms;
    }

    /**
     * @return 对应区间
     */
    public VersionInterval getInterval() {
        return interval;
    }

    @Override
    public boolean test(Version version) {
        if (version == null) {
            return false;
        }
        if ("*".equals(expression.trim())) {
            return true;
        }
        // 含 OR 备选（||）时整串委托 VersionRange 做 AND/OR 组合判定，避免 terms 路径把
        // 备选支误并入逐项 AND。
        if (expression.contains("||")) {
            return VersionRange.matches(expression, version.getFriendlyString());
        }
        if (!terms.isEmpty()) {
            for (PredicateTerm term : terms) {
                if (!term.operator().test(term.version(), version)) {
                    return false;
                }
            }
            return true;
        }
        return VersionRange.matches(expression, version.getFriendlyString());
    }

    /**
     * 解析单个谓词串。
     *
     * @param predicate 谓词串
     * @return 谓词
     * @throws VersionParsingException 保留签名位；当前版本段非法时由 VersionRange 判定
     */
    public static VersionPredicate parse(String predicate) throws VersionParsingException {
        if (predicate == null || predicate.isBlank() || "*".equals(predicate.trim())) {
            return new VersionPredicate(Collections.emptyList(), VersionInterval.INFINITE, "*");
        }
        String expression = predicate.trim();
        List<PredicateTerm> terms = new ArrayList<>();
        for (String token : splitAnd(expression)) {
            PredicateTerm term = parseTerm(token);
            if (term != null) {
                terms.add(term);
            }
        }
        return new VersionPredicate(terms, VersionInterval.INFINITE, expression);
    }

    /**
     * 解析谓词串集合（集合内各谓词为 OR 备选：任一谓词命中即通过，对齐上游
     * {@code ModDependencyImpl#matches} 与 {@code VersionInterval.or}）。
     *
     * @param predicates 谓词串集合
     * @return 谓词列表
     * @throws VersionParsingException 保留签名位
     */
    public static List<VersionPredicate> parse(Collection<String> predicates) throws VersionParsingException {
        List<VersionPredicate> result = new ArrayList<>();
        if (predicates != null) {
            for (String p : predicates) {
                result.add(parse(p));
            }
        }
        return result;
    }

    /**
     * 集合 OR 判定：任一谓词命中即通过；集合为空视为任意版本。
     *
     * @param predicates 谓词集合
     * @param version    待判定版本
     * @return 命中返回 true
     */
    public static boolean anyMatch(Collection<VersionPredicate> predicates, Version version) {
        if (predicates == null || predicates.isEmpty()) {
            return true;
        }
        for (VersionPredicate predicate : predicates) {
            if (predicate.test(version)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> splitAnd(String expression) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c == '[' || c == '(') {
                depth++;
            } else if (c == ']' || c == ')') {
                depth--;
            }
            if (((c == ',' && depth == 0) || (Character.isWhitespace(c) && depth == 0)) && current.length() > 0) {
                out.add(current.toString().trim());
                current.setLength(0);
            } else if (!Character.isWhitespace(c) || depth > 0) {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            out.add(current.toString().trim());
        }
        return out;
    }

    private static PredicateTerm parseTerm(String token) {
        for (String op : new String[]{">=", "<=", ">", "<", "^", "~", "="}) {
            if (token.startsWith(op)) {
                String ref = token.substring(op.length()).trim();
                if (ref.isEmpty()) {
                    return null;
                }
                VersionComparisonOperator operator = VersionComparisonOperator.parse(op);
                return new PredicateTerm(operator, Version.of(ref));
            }
        }
        return new PredicateTerm(VersionComparisonOperator.EQUAL, Version.of(token));
    }
}
