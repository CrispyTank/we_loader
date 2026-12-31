package io.weloader.resolve.mapping;

import java.util.Objects;

/**
 * intermediary ↔ obf ↔ named 三向解析器：在 {@link TinyMappings} 与 {@link NamedMappings}
 * 之上提供面向调用方的查询入口。
 *
 * <p>查询未命中一律返回 {@code null}，调用方可据此区分“映射缺失”与“映射到空名”。
 * 本解析器不持有、也不加载真实 MC 映射数据；真实映射 blob 运行时从本地 mc-sdk 路径加载，
 * 不随源码/产物再分发。三向联接以 obf 内部名为唯一键：intermediary→named 经
 * intermediary→obf→named 中转，不用 FQN 直接匹配。</p>
 *
 * <p>类加载委派仍以 intermediary→obf 为准；named 段仅用于展示 / 命名，不参与类委派。</p>
 */
public final class IntermediaryResolver {

    private final TinyMappings mappings;
    private final NamedMappings named;

    /**
     * @param mappings 已解析的 intermediary ↔ obf 模型（不可为 null）
     */
    public IntermediaryResolver(TinyMappings mappings) {
        this(mappings, NamedMappings.empty());
    }

    /**
     * @param mappings 已解析的 intermediary ↔ obf 模型（不可为 null）
     * @param named    已解析的 obf ↔ named 模型；null 按空模型处理
     */
    public IntermediaryResolver(TinyMappings mappings, NamedMappings named) {
        this.mappings = Objects.requireNonNull(mappings, "mappings");
        this.named = named == null ? NamedMappings.empty() : named;
    }

    /**
     * intermediary 内部名 → obf 内部名。
     *
     * @param intermediaryInternalName intermediary 类内部名
     * @return obf 内部名；未命中返回 {@code null}
     */
    public String intermediaryToObf(String intermediaryInternalName) {
        return mappings.classToOfficial(intermediaryInternalName);
    }

    /**
     * obf 内部名 → intermediary 内部名。
     *
     * @param obfInternalName obf 类内部名
     * @return intermediary 内部名；未命中返回 {@code null}
     */
    public String obfToIntermediary(String obfInternalName) {
        return mappings.classToIntermediary(obfInternalName);
    }

    /**
     * obf 内部名 → named FQN（点分）。
     *
     * @param obfInternalName obf 类内部名
     * @return named FQN；未命中返回 {@code null}
     */
    public String obfToNamed(String obfInternalName) {
        return named.classToNamed(obfInternalName);
    }

    /**
     * named FQN → obf 内部名。
     *
     * @param namedFqn named 类 FQN（点分）
     * @return obf 内部名；未命中返回 {@code null}
     */
    public String namedToObf(String namedFqn) {
        return named.classToObf(namedFqn);
    }

    /**
     * intermediary 内部名 → named FQN：经 intermediary→obf→named 中转（以 obf 为键）。
     *
     * @param intermediaryInternalName intermediary 类内部名
     * @return named FQN；任一段未命中返回 {@code null}
     */
    public String intermediaryToNamed(String intermediaryInternalName) {
        String obf = mappings.classToOfficial(intermediaryInternalName);
        return obf == null ? null : named.classToNamed(obf);
    }

    /**
     * intermediary 字段名 → obf 字段名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor        字段描述符
     * @param intermediaryName  intermediary 字段名
     * @return obf 字段名；未命中返回 {@code null}
     */
    public String fieldIntermediaryToObf(String ownerIntermediary, String descriptor, String intermediaryName) {
        return mappings.fieldToOfficial(ownerIntermediary, descriptor, intermediaryName);
    }

    /**
     * obf 字段名 → intermediary 字段名。
     *
     * @param ownerOfficial  归属类 obf 内部名
     * @param descriptor     字段描述符
     * @param officialName   obf 字段名
     * @return intermediary 字段名；未命中返回 {@code null}
     */
    public String fieldObfToIntermediary(String ownerOfficial, String descriptor, String officialName) {
        return mappings.fieldToIntermediary(ownerOfficial, descriptor, officialName);
    }

    /**
     * intermediary 方法名 → obf 方法名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor         方法描述符
     * @param intermediaryName   intermediary 方法名
     * @return obf 方法名；未命中返回 {@code null}
     */
    public String methodIntermediaryToObf(String ownerIntermediary, String descriptor, String intermediaryName) {
        return mappings.methodToOfficial(ownerIntermediary, descriptor, intermediaryName);
    }

    /**
     * obf 方法名 → intermediary 方法名。
     *
     * @param ownerOfficial 归属类 obf 内部名
     * @param descriptor    方法描述符
     * @param officialName  obf 方法名
     * @return intermediary 方法名；未命中返回 {@code null}
     */
    public String methodObfToIntermediary(String ownerOfficial, String descriptor, String officialName) {
        return mappings.methodToIntermediary(ownerOfficial, descriptor, officialName);
    }
}
