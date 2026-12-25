package io.weloader.compat.neoforge;

import io.weloader.exception.ModParseException;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSide;
import io.weloader.mod.ModSource;
import io.weloader.core.resource.ResourceAccessor;
import io.weloader.util.Toml;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * NeoForge 格式元数据解析器：读取 {@code META-INF/neoforge.mods.toml}
 * （兼容旧名 {@code META-INF/mods.toml}）并翻译为 {@link ModMetadata}。
 *
 * <p>支持顶层 {@code modLoader} / {@code loaderVersion}；{@code [[mods]]} 数组表取第一条模组记录，
 * 解析 {@code modId}、{@code version}、{@code displayName}、{@code authors}、{@code description}；
 * {@code [[dependencies]]} 块按 {@code type} / {@code mandatory} 区分必需与可选依赖，
 * 并读取 {@code versionRange} 与 {@code ordering}（排序提示，缺省 NONE）：
 * 必需依赖进入依赖图，可选依赖仅记录。主类由 toml {@code entrypoint} 给出，
 * 类上的 {@code @Mod} 注解由加载器在类加载后补充识别。</p>
 */
public final class NeoForgeMetadataParser {

    private NeoForgeMetadataParser() {
    }

    /**
     * 解析 neoforge.mods.toml / mods.toml。
     *
     * @param accessor 模组资源访问器
     * @return 翻译后的元数据
     * @throws ModParseException 缺少 modId 或格式非法
     */
    @SuppressWarnings("unchecked")
    public static ModMetadata parse(ResourceAccessor accessor) {
        String path = accessor.exists("META-INF/neoforge.mods.toml")
                ? "META-INF/neoforge.mods.toml"
                : "META-INF/mods.toml";
        String text;
        try {
            text = new String(accessor.read(path), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ModParseException("读取 " + path + " 失败: " + e.getMessage(), e);
        }

        Map<String, Object> root;
        try {
            root = Toml.parse(text);
        } catch (ModParseException e) {
            throw new ModParseException("NeoForge 元数据 TOML 解析失败: " + e.getMessage(), e);
        }

        Map<String, Object> modsTable = firstModsTable(root);
        String modId = asString(modsTable.get("modId"));
        if (modId == null || modId.isBlank()) {
            throw new ModParseException("NeoForge 模组缺少必填字段: modId");
        }
        String version = asStringOrDefault(modsTable.get("version"), "1.0.0");
        String displayName = asStringOrDefault(modsTable.get("displayName"), modId);
        String authors = asStringOrDefault(modsTable.get("authors"), "");
        String description = asStringOrDefault(modsTable.get("description"), "");
        String entrypoint = asString(modsTable.get("entrypoint"));
        String modLoader = asStringOrDefault(root.get("modLoader"), "");
        String loaderVersion = asStringOrDefault(root.get("loaderVersion"), "");

        ModMetadata.Builder b = new ModMetadata.Builder()
                .source(ModSource.NEOFORGE)
                .id(modId)
                .name(displayName)
                .version(version)
                .authors(authors)
                .description(description)
                .modLoader(modLoader)
                .loaderVersion(loaderVersion)
                .side(ModSide.MAIN);
        if (entrypoint != null && !entrypoint.isBlank()) {
            b.entrypoint(entrypoint);
        }

        parseDependencies(b, root, modId);
        return b.build();
    }

    @SuppressWarnings("unchecked")
    private static void parseDependencies(ModMetadata.Builder b, Map<String, Object> root, String modId) {
        Object deps = root.get("dependencies");
        if (!(deps instanceof List)) {
            return;
        }
        for (Object entry : (List<Object>) deps) {
            if (!(entry instanceof Map)) {
                continue;
            }
            Map<String, Object> dep = (Map<String, Object>) entry;
            String depId = asString(dep.get("modId"));
            if (depId == null || depId.isBlank()) {
                throw new ModParseException("模组 [" + modId + "] 的 [[dependencies]] 缺少必填字段: modId");
            }
            String type = asStringOrDefault(dep.get("type"), "optional");
            boolean mandatory = Boolean.TRUE.equals(dep.get("mandatory"));
            String range = asStringOrDefault(dep.get("versionRange"), "*");
            String ordering = asStringOrDefault(dep.get("ordering"), "NONE");
            boolean required = mandatory || "required".equalsIgnoreCase(type);
            if (required) {
                b.depend(depId, range);
                b.dependOrdering(depId, ordering);
            } else {
                b.optionalDepend(depId, range);
                b.optionalDependOrdering(depId, ordering);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> firstModsTable(Map<String, Object> root) {
        Object mods = root.get("mods");
        if (mods instanceof List && !((List<Object>) mods).isEmpty()) {
            Object first = ((List<Object>) mods).get(0);
            if (first instanceof Map) {
                return (Map<String, Object>) first;
            }
        }
        return root;
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String asStringOrDefault(Object value, String fallback) {
        String s = asString(value);
        return (s == null || s.isBlank()) ? fallback : s;
    }
}
