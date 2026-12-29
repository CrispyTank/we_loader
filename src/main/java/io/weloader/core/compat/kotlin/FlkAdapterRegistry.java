package io.weloader.core.compat.kotlin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FLK（Fabric Language Kotlin）语言适配器注册位接缝。
 *
 * <p>对齐上游 {@code fabric.mod.json} 的 {@code languageAdapters} 段：上游把
 * {@code "kotlin" → net.fabricmc.language.kotlin.KotlinAdapter} 登记为 loader 语言插件。
 * 本加载器侧保留同一注册位：适配器 id 映射到自研解析路径（{@code KotlinEntrypointResolver}），
 * 上游 FLK 实现类构件不在本加载器内分发（合规边界）。</p>
 *
 * <p>真实语言插件发现链路（扫描模组语言适配器声明、按类名加载上游/第三方适配器实现）
 * 依赖真实模组类路径与 FLK 构件，无头环境不可验，标 {@code BLOCKED-on-real-MC}。</p>
 */
public final class FlkAdapterRegistry {

    /** 适配器登记记录。 */
    public record AdapterEntry(String adapterId, String resolverClassName, String upstreamReference) {
    }

    private static final Map<String, AdapterEntry> ENTRIES = new LinkedHashMap<>();

    static {
        ENTRIES.put("kotlin", new AdapterEntry("kotlin",
                "io.weloader.core.compat.KotlinEntrypointResolver",
                "net.fabricmc.language.kotlin.KotlinAdapter"));
    }

    private FlkAdapterRegistry() {
    }

    /**
     * 登记一个语言适配器接缝（装配层预留位）。
     *
     * @param adapterId       适配器 id（对应 entrypoint 的 adapter 字段）
     * @param resolverClassName 自研解析路径类名
     * @param upstreamReference 上游参考实现类名（仅留痕，不加载）
     */
    public static void register(String adapterId, String resolverClassName, String upstreamReference) {
        if (adapterId == null || adapterId.isBlank()) {
            return;
        }
        ENTRIES.put(adapterId.trim(), new AdapterEntry(adapterId.trim(),
                resolverClassName, upstreamReference));
    }

    /**
     * @param adapterId 适配器 id
     * @return 是否已登记
     */
    public static boolean isRegistered(String adapterId) {
        return adapterId != null && ENTRIES.containsKey(adapterId);
    }

    /**
     * @return 已登记适配器记录（不可变视图）
     */
    public static List<AdapterEntry> registeredAdapters() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES.values()));
    }

    /**
     * @param adapterId 适配器 id
     * @return 对应登记记录，未登记返回空
     */
    public static AdapterEntry get(String adapterId) {
        return adapterId == null ? null : ENTRIES.get(adapterId);
    }

    /**
     * 真实第三方/上游适配器类加载是否已接入。恒为 {@code false}（BLOCKED-on-real-MC）。
     *
     * @return false
     */
    public static boolean isExternalAdapterLoadingEnabled() {
        return false;
    }
}
