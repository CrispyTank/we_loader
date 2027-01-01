package io.weloader.core.compat.mixin;

import io.weloader.exception.ModParseException;
import io.weloader.util.Json;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Mixin JSON 配置解析器（beta.9）。
 *
 * <p>读取模组 jar 内 {@code sodium.mixins.json} / {@code jei.mixins.json} 形态的配置：{@code package}、
 * {@code required}、{@code compatibilityLevel}、{@code plugin}、{@code mixins}/{@code common}/{@code client}
 * 字符串列表。列表条目按 {@code package} 拼成全限定类名，点分隔归一化为斜杠内部名，再经
 * {@link MixinSpecParser#normalizeTarget(String)} 走 intermediary→obf 翻译（非 intermediary / 未命中恒等保留）。</p>
 *
 * <p>本轮不解析 {@code @Overwrite/@Shadow/@Redirect/@Accessor} 等种类的成员语义，也不做真实类字节改写；
 * 未覆盖种类见 B2 缺口清单。</p>
 */
public final class MixinConfigParser {

    private MixinConfigParser() {
    }

    /**
     * 解析 mixin JSON 文本。
     *
     * @param json JSON 文本
     * @return 解析后的不可变配置模型
     * @throws ModParseException 根节点非对象或条目为空
     */
    public static MixinConfig parse(String json) {
        Object root = Json.parse(json);
        if (!(root instanceof Map<?, ?> map)) {
            throw new ModParseException("mixin 配置根节点不是 JSON 对象");
        }
        String packageName = Json.asString(map.get("package"));
        boolean required = booleanOrDefault(map.get("required"), true);
        String compatibilityLevel = Json.asString(map.get("compatibilityLevel"));
        String plugin = Json.asString(map.get("plugin"));

        List<MixinConfig.MixinEntry> entries = new ArrayList<>();
        addEntries(map, "mixins", packageName, entries);
        addEntries(map, "common", packageName, entries);
        addEntries(map, "client", packageName, entries);
        return new MixinConfig(packageName, required, compatibilityLevel, plugin, entries);
    }

    /** 把某一来源列表内的条目按 package 拼全限定内部名并翻译，追加到条目表。 */
    private static void addEntries(Map<?, ?> map, String listKey, String packageName,
                                   List<MixinConfig.MixinEntry> entries) {
        Object list = map.get(listKey);
        if (!(list instanceof List<?> items)) {
            return;
        }
        for (Object item : items) {
            String entry = Json.asString(item);
            if (entry == null || entry.isBlank()) {
                throw new ModParseException("mixin 配置条目为空: " + listKey);
            }
            String dotted = packageName == null || packageName.isBlank()
                    ? entry.trim()
                    : packageName.trim() + "." + entry.trim();
            String internal = dotted.replace('.', '/');
            String translated = MixinSpecParser.normalizeTarget(internal);
            entries.add(new MixinConfig.MixinEntry(translated, listKey));
        }
    }

    private static boolean booleanOrDefault(Object value, boolean fallback) {
        if (value instanceof Boolean b) {
            return b;
        }
        return fallback;
    }
}
