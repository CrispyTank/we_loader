package net.fabricmc.loader.api.metadata;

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
 * <p>自研兼容对象模型：保留运算符项与区间；真实谓词求值以内部
 * {@code VersionRange} 字符串匹配为准，本壳仅暴露结构访问位。</p>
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

    /**
     * @param terms    谓词项列表
     * @param interval 对应区间
     */
    public VersionPredicate(Collection<PredicateTerm> terms, VersionInterval interval) {
        this.terms = terms == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(terms));
        this.interval = interval == null ? VersionInterval.INFINITE : interval;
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
        for (PredicateTerm term : terms) {
            if (!term.operator().test(term.version(), version)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 解析单个谓词串。自研兼容实现：保留解析入口签名，壳内不做完整语法解析。
     *
     * @param predicate 谓词串
     * @return 谓词壳
     * @throws VersionParsingException 保留签名位；当前不抛出
     */
    public static VersionPredicate parse(String predicate) throws VersionParsingException {
        return new VersionPredicate(Collections.emptyList(), VersionInterval.INFINITE);
    }

    /**
     * 解析谓词串集合。
     *
     * @param predicates 谓词串集合
     * @return 谓词壳列表
     * @throws VersionParsingException 保留签名位；当前不抛出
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
}
