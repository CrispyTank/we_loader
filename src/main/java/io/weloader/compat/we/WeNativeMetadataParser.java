package io.weloader.compat.we;

import io.weloader.exception.ModParseException;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSide;
import io.weloader.mod.ModSource;
import io.weloader.core.resource.ResourceAccessor;
import io.weloader.util.Json;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * WE Loader 原生格式元数据解析器：读取 {@code we.mod.json}。
 *
 * <p>元数据文件可缺省；缺省时由主类上的 {@code @Mod} 注解提供 id/name/version/authors，
 * 解析结果中的空字段由加载器在类加载后用注解补齐。</p>
 */
public final class WeNativeMetadataParser {

    private WeNativeMetadataParser() {
    }

    /**
     * 解析 we.mod.json（文件不存在时返回仅带来源类型的半成品元数据）。
     *
     * @param accessor 模组资源访问器
     * @return 元数据
     * @throws ModParseException JSON 格式非法
     */
    @SuppressWarnings("unchecked")
    public static ModMetadata parse(ResourceAccessor accessor) {
        ModMetadata.Builder b = new ModMetadata.Builder()
                .source(ModSource.WE)
                .side(ModSide.MAIN);

        if (!accessor.exists("we.mod.json")) {
            return b.build();
        }
        String text;
        try {
            text = new String(accessor.read("we.mod.json"), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ModParseException("读取 we.mod.json 失败: " + e.getMessage(), e);
        }
        Object root = Json.parse(text);
        if (!(root instanceof Map)) {
            throw new ModParseException("we.mod.json 根节点必须为对象");
        }
        Map<String, Object> m = (Map<String, Object>) root;

        String id = asString(m.get("id"));
        if (id != null && !id.isBlank()) {
            b.id(id);
        }
        b.name(asStringOrDefault(m.get("name"), ""));
        b.version(asStringOrDefault(m.get("version"), "1.0.0"));
        b.authors(asStringOrDefault(m.get("authors"), ""));

        String entrypoint = asString(m.get("entrypoint"));
        if (entrypoint != null && !entrypoint.isBlank()) {
            b.entrypoint(entrypoint);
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

        bindNestedJars(m, b);
        return b.build();
    }

    /**
     * 绑定顶层 {@code jars} 数组（内嵌 jar 依赖）；条目为对象取 {@code file}，否则按纯字符串。
     * 空段/非法条目留痕跳过，不抛错。
     */
    @SuppressWarnings("unchecked")
    private static void bindNestedJars(Map<String, Object> m, ModMetadata.Builder b) {
        Object jars = m.get("jars");
        if (!(jars instanceof List)) {
            return;
        }
        for (Object item : (List<Object>) jars) {
            String path = null;
            if (item instanceof Map) {
                path = asString(((Map<String, Object>) item).get("file"));
            } else if (item instanceof String) {
                path = (String) item;
            }
            // 形如 "{ ... }" 的退化原始串按非法条目跳过，不挂脏路径。
            if (path != null && !path.isBlank() && !path.trim().startsWith("{")) {
                b.nestedJar(path.trim());
            }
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
