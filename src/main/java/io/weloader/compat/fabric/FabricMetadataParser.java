package io.weloader.compat.fabric;

import io.weloader.exception.ModParseException;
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
 * {@code server} → SERVER；{@code depends} 支持对象映射或字符串列表。</p>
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
        String authors = parseAuthors(m.get("authors"));

        ModMetadata.Builder b = new ModMetadata.Builder()
                .source(ModSource.FABRIC)
                .id(id)
                .name(name)
                .version(version)
                .authors(authors);

        Object entrypoints = m.get("entrypoints");
        if (entrypoints instanceof Map) {
            Map<String, Object> ep = (Map<String, Object>) entrypoints;
            bindEntrypoints(b, ep, "main", ModSide.MAIN);
            bindEntrypoints(b, ep, "client", ModSide.CLIENT);
            bindEntrypoints(b, ep, "server", ModSide.SERVER);
        }

        Object depends = m.get("depends");
        if (depends instanceof Map) {
            for (Map.Entry<String, Object> e : ((Map<String, Object>) depends).entrySet()) {
                b.depend(e.getKey(), asStringOrDefault(e.getValue(), "*"));
            }
        } else if (depends instanceof List) {
            for (Object dep : (List<Object>) depends) {
                b.depend(asString(dep), "*");
            }
        }
        return b.build();
    }

    @SuppressWarnings("unchecked")
    private static void bindEntrypoints(ModMetadata.Builder b, Map<String, Object> ep,
                                        String key, ModSide side) {
        Object value = ep.get(key);
        if (value == null) {
            return;
        }
        for (String className : asStringList(value)) {
            b.entrypoint(side, className);
            b.entrypoint(className);
        }
    }

    private static String parseAuthors(Object authors) {
        if (authors == null) {
            return "";
        }
        List<String> list = asStringList(authors);
        return String.join(", ", list);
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
