package io.weloader.compat.fabric;

import io.weloader.exception.ModParseException;
import io.weloader.mod.EntrypointRef;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSide;
import io.weloader.mod.ModSource;
import io.weloader.core.resource.ResourceAccessor;
import io.weloader.util.Json;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Fabric 格式元数据解析器：读取 {@code fabric.mod.json} 并翻译为 {@link ModMetadata}。
 *
 * <p>入口点映射：{@code entrypoints.main} → MAIN 侧，{@code client} → CLIENT，
 * {@code server} → SERVER；入口类型与类名的对应关系保留在元数据的按侧别映射中。
 * {@code depends} 为必需依赖（对象映射或字符串列表），{@code recommends} 为推荐依赖，
 * 仅记录不阻断；{@code suggests/conflicts/breaks} 按对应类型登记。
 * 缺失的可选字段给安全默认值，不抛错。</p>
 */
public final class FabricMetadataParser {

    private FabricMetadataParser() {
    }

    /**
     * 解析 fabric.mod.json。
     *
     * @param accessor 模组资源访问器
     * @return 翻译后的元数据
     * @throws ModParseException 元数据缺失或格式非法
     */
    @SuppressWarnings("unchecked")
    public static ModMetadata parse(ResourceAccessor accessor) {
        String text = readText(accessor, "fabric.mod.json");
        Object root = Json.parse(text);
        if (!(root instanceof Map)) {
            throw new ModParseException("fabric.mod.json 根节点必须为对象");
        }
        Map<String, Object> m = (Map<String, Object>) root;

        String id = asString(m.get("id"));
        if (id == null || id.isBlank()) {
            throw new ModParseException("Fabric 模组缺少必填字段: id");
        }
        String version = asString(m.get("version"));
        if (version == null || version.isBlank()) {
            throw new ModParseException("Fabric 模组 [" + id + "] 缺少必填字段: version");
        }
        String name = asStringOrDefault(m.get("name"), id);
        String authors = parseJoined(m.get("authors"));
        String description = asStringOrDefault(m.get("description"), "");
        String contributors = parseJoined(m.get("contributors"));

        ModMetadata.Builder b = new ModMetadata.Builder()
                .source(ModSource.FABRIC)
                .id(id)
                .name(name)
                .version(version)
                .authors(authors)
                .description(description)
                .contributors(contributors);

        bindEntrypoints(m, b);

        bindDepends(m.get("depends"), b::depend);
        bindDepends(m.get("recommends"), b::optionalDepend);
        bindDepends(m.get("suggests"), b::suggest);
        bindDepends(m.get("conflicts"), b::conflict);
        bindDepends(m.get("breaks"), b::breakDependency);

        bindProvides(m.get("provides"), b);
        bindEnvironment(m.get("environment"), b);
        bindContact(m.get("contact"), b);
        bindLicense(m.get("license"), b);
        bindIcon(m.get("icon"), b);
        bindLanguageAdapters(m.get("languageAdapters"), b);
        bindNestedJars(m.get("jars"), b);

        b.accessWidener(asString(m.get("accessWidener")));

        return b.build();
    }

    @SuppressWarnings("unchecked")
    private static void bindEntrypoints(Map<String, Object> m, ModMetadata.Builder b) {
        Object entrypoints = m.get("entrypoints");
        if (entrypoints instanceof Map) {
            Map<String, Object> ep = (Map<String, Object>) entrypoints;
            for (Map.Entry<String, Object> entry : ep.entrySet()) {
                String key = entry.getKey();
                ModSide side = sideOfEntrypointKey(key);
                List<Object> items = entry.getValue() instanceof List
                        ? (List<Object>) entry.getValue()
                        : java.util.Collections.singletonList(entry.getValue());
                for (Object item : items) {
                    EntrypointRef ref = toEntrypointRef(key, item);
                    b.entrypoint(side, ref);
                    b.entrypoint(ref);
                }
            }
        }
    }

    /**
     * 入口键 → 运行侧别映射；未知键（{@code modmenu}、{@code jei_mod_plugin} 等）
     * 不丢弃，按通用侧登记并保留原始键名。
     *
     * @param key Fabric 入口键
     * @return 对应侧别
     */
    private static ModSide sideOfEntrypointKey(String key) {
        return switch (key) {
            case "client" -> ModSide.CLIENT;
            case "server" -> ModSide.SERVER;
            default -> ModSide.MAIN;
        };
    }

    /**
     * 解析入口条目为引用：字符串默认 java 适配器；对象条目读取 {@code adapter} 与 {@code value}。
     *
     * @param key  原始入口键
     * @param item 原始条目（字符串或对象）
     * @return 入口引用
     */
    @SuppressWarnings("unchecked")
    private static EntrypointRef toEntrypointRef(String key, Object item) {
        if (item instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) item;
            String adapter = asString(m.get("adapter"));
            String val = asString(m.get("value"));
            return EntrypointRef.of(adapter, key, val);
        }
        return EntrypointRef.java(key, asString(item));
    }

    @SuppressWarnings("unchecked")
    private static void bindDepends(Object depends, java.util.function.BiConsumer<String, String> consumer) {
        if (depends instanceof Map) {
            for (Map.Entry<String, Object> e : ((Map<String, Object>) depends).entrySet()) {
                consumer.accept(e.getKey(), versionPredicate(e.getValue()));
            }
        } else if (depends instanceof List) {
            for (Object dep : (List<Object>) depends) {
                consumer.accept(asString(dep), "*");
            }
        }
    }

    /**
     * 版本谓词取值：字符串直接保留；数组按 Fabric 语义视为 OR 备选（以 {@code ||} 连接），
     * 避免把 {@code ["0.5.x"]} 的数组字面量括号误当区间谓词。
     *
     * @param value 原始版本值（字符串或数组）
     * @return 版本范围串
     */
    @SuppressWarnings("unchecked")
    private static String versionPredicate(Object value) {
        if (value instanceof List) {
            List<String> parts = new ArrayList<>();
            for (Object o : (List<Object>) value) {
                String s = asString(o);
                if (s != null && !s.isBlank()) {
                    parts.add(s);
                }
            }
            return parts.isEmpty() ? "*" : String.join(" || ", parts);
        }
        return asStringOrDefault(value, "*");
    }

    @SuppressWarnings("unchecked")
    private static void bindProvides(Object provides, ModMetadata.Builder b) {
        if (provides instanceof List) {
            for (Object p : (List<Object>) provides) {
                b.provide(asString(p));
            }
        }
    }

    private static void bindEnvironment(Object environment, ModMetadata.Builder b) {
        b.environment(asString(environment));
    }

    @SuppressWarnings("unchecked")
    private static void bindContact(Object contact, ModMetadata.Builder b) {
        if (contact instanceof Map) {
            for (Map.Entry<String, Object> e : ((Map<String, Object>) contact).entrySet()) {
                b.contact(e.getKey(), asString(e.getValue()));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void bindLicense(Object license, ModMetadata.Builder b) {
        if (license instanceof List) {
            for (Object l : (List<Object>) license) {
                b.license(asString(l));
            }
        } else {
            b.license(asString(license));
        }
    }

    private static void bindIcon(Object icon, ModMetadata.Builder b) {
        if (icon instanceof Map) {
            // 上游 icon 可为 尺寸→路径 的对象；B1 壳内取首个值
            Map<?, ?> map = (Map<?, ?>) icon;
            if (!map.isEmpty()) {
                b.iconPath(asString(map.values().iterator().next()));
            }
        } else {
            b.iconPath(asString(icon));
        }
    }

    @SuppressWarnings("unchecked")
    private static void bindLanguageAdapters(Object adapters, ModMetadata.Builder b) {
        if (adapters instanceof Map) {
            for (Map.Entry<String, Object> e : ((Map<String, Object>) adapters).entrySet()) {
                b.languageAdapter(e.getKey(), asString(e.getValue()));
            }
        }
    }

    /**
     * 解析 {@code jars} 段：嵌套 jar 数组，条目可为对象 {@code {"file": "..."}} 或纯字符串。
     * 段缺失给空表；条目格式非法只留痕跳过，不抛错。
     */
    @SuppressWarnings("unchecked")
    private static void bindNestedJars(Object jars, ModMetadata.Builder b) {
        if (!(jars instanceof List)) {
            return;
        }
        for (Object item : (List<Object>) jars) {
            String path = null;
            if (item instanceof Map) {
                path = asString(((Map<String, Object>) item).get("file"));
            } else {
                path = asString(item);
            }
            if (path != null && !path.isBlank()) {
                b.nestedJar(path.trim());
            }
        }
    }

    private static String parseJoined(Object authors) {
        return String.join(", ", asStringList(authors));
    }

    @SuppressWarnings("unchecked")
    private static List<String> asStringList(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof List) {
            for (Object o : (List<Object>) value) {
                String s = asString(o);
                if (s != null && !s.isBlank()) {
                    result.add(s);
                }
            }
        } else {
            String s = asString(value);
            if (s != null && !s.isBlank()) {
                result.add(s);
            }
        }
        return result;
    }

    private static String readText(ResourceAccessor accessor, String path) {
        try {
            return new String(accessor.read(path), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ModParseException("读取 " + path + " 失败: " + e.getMessage(), e);
        }
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String asStringOrDefault(Object value, String fallback) {
        String s = asString(value);
        return (s == null || s.isBlank()) ? fallback : s;
    }
}
