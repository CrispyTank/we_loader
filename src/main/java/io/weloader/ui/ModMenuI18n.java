package io.weloader.ui;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 内置模组菜单本地化（i18n）解析层。
 *
 * <p>不依赖 MC 资源包注册：内置 en_us / zh_cn / zh_classical 三套文案；其余语言或缺失 key 一律
 * 回落 en_us，绝不把 key 名泄漏到界面，也不因未知 locale 抛异常。locale 码归一化（小写、`-`→`_`）后
 * 按 精确 → 语言前缀 → en_us 顺序查找。</p>
 *
 * <p>本类为纯 Java 实现，不引用任何 MC 类型；运行时由面板把当前 locale 码传入 {@link #resolve}。
 * 示例模组自身的名称/简介属于模组数据，不在本层翻译。</p>
 */
public final class ModMenuI18n {

    /** 兜底语言码，任何缺失都回落到它。 */
    public static final String FALLBACK = "en_us";

    private static final Map<String, Map<String, String>> BUNDLES = new HashMap<>();

    static {
        Map<String, String> enUs = new LinkedHashMap<>();
        enUs.put("menu.entry", "Mods");
        enUs.put("menu.title", "Installed Mods (%d)");
        enUs.put("menu.done", "Done");
        enUs.put("label.version", "Version");
        enUs.put("label.author", "Author");
        enUs.put("label.source", "Source");
        enUs.put("search.placeholder", "Search...");
        enUs.put("list.empty", "No mods installed");
        enUs.put("list.noMatch", "No matching mods");
        BUNDLES.put(FALLBACK, enUs);

        Map<String, String> zhCn = new LinkedHashMap<>();
        zhCn.put("menu.entry", "模组");
        zhCn.put("menu.title", "已安装模组 (%d)");
        zhCn.put("menu.done", "完成");
        zhCn.put("label.version", "版本");
        zhCn.put("label.author", "作者");
        zhCn.put("label.source", "来源");
        zhCn.put("search.placeholder", "搜索…");
        zhCn.put("list.empty", "无已安装模组");
        zhCn.put("list.noMatch", "无匹配模组");
        BUNDLES.put("zh_cn", zhCn);

        Map<String, String> zhClassical = new LinkedHashMap<>();
        zhClassical.put("menu.entry", "模組");
        zhClassical.put("menu.title", "已裝之模（%d）");
        zhClassical.put("menu.done", "畢");
        zhClassical.put("label.version", "版本");
        zhClassical.put("label.author", "作者");
        zhClassical.put("label.source", "所自");
        zhClassical.put("search.placeholder", "檢索…");
        zhClassical.put("list.empty", "未有安裝之模");
        zhClassical.put("list.noMatch", "無相合之模");
        BUNDLES.put("zh_classical", zhClassical);
    }

    private ModMenuI18n() {
    }

    /**
     * 解析 key 文案。
     *
     * @param locale  当前语言码（可空，空则回落 en_us）
     * @param key     文案 key
     * @param args    占位符参数（%d 等），可空
     * @return 本地化文案；key 不存在时回落 en_us 同 key，仍不存在则返回 key 本身（理论上不会发生）
     */
    public static String resolve(String locale, String key, Object... args) {
        String normalized = normalize(locale);
        Map<String, String> bundle = BUNDLES.get(normalized);
        if (bundle == null) {
            String prefix = prefix(normalized);
            bundle = BUNDLES.get(prefix);
        }
        if (bundle == null) {
            bundle = BUNDLES.get(FALLBACK);
        }
        String text = bundle.get(key);
        if (text == null) {
            text = BUNDLES.get(FALLBACK).get(key);
        }
        if (text == null) {
            return key;
        }
        if (args != null && args.length > 0) {
            return String.format(text, args);
        }
        return text;
    }

    /** 内置支持的语言码是否包含指定 locale（用于自测断言）。 */
    public static boolean hasBundle(String locale) {
        return BUNDLES.containsKey(normalize(locale));
    }

    /** 已注册的全部 key（只读，供自测核对覆盖度）。 */
    public static Map<String, String> bundledKeys() {
        return Collections.unmodifiableMap(BUNDLES.get(FALLBACK));
    }

    private static String normalize(String locale) {
        if (locale == null || locale.isBlank()) {
            return FALLBACK;
        }
        return locale.trim().toLowerCase().replace('-', '_');
    }

    private static String prefix(String normalized) {
        int idx = normalized.indexOf('_');
        return idx > 0 ? normalized.substring(0, idx) : normalized;
    }
}
