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
 * <p>支持顶层 {@code modLoader} / {@code loaderVersion}；{@code [[mods]]} 数组表遍历全部条目，
 * 标量字段首条非空值优先；解析 {@code modId/version/displayName/authors/description/
 * icon/logoFile/license/credits/environment(side)/updateJSONURL}；
 * {@code [[dependencies]]} 块按 {@code type/mandatory} 区分必需与可选依赖；
 * {@code [[mixins]]/[[accessTransformers]]}、顶层 {@code enumExtensions/featureFlags/
 * issueTrackerURL} 登记到元数据扩展位。真实 FML 调度绑定为 B2。</p>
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

        List<Map<String, Object>> modsTables = modsTables(root);
        Map<String, Object> primary = modsTables.isEmpty() ? root : modsTables.get(0);

        String modId = asString(primary.get("modId"));
        if (modId == null || modId.isBlank()) {
            throw new ModParseException("NeoForge 模组缺少必填字段: modId");
        }
        String version = asStringOrDefault(primary.get("version"), "1.0.0");
        String displayName = asStringOrDefault(primary.get("displayName"), modId);
        String authors = asStringOrDefault(primary.get("authors"), "");
        String description = asStringOrDefault(primary.get("description"), "");
        String entrypoint = asString(primary.get("entrypoint"));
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
                .side(resolveSide(firstNonEmpty(primary, "environment", "side")));

        // 额外 mods 条目标记为 provides（别名 id），不替换主 id
        for (int i = 1; i < modsTables.size(); i++) {
            String extraId = asString(modsTables.get(i).get("modId"));
            if (extraId != null && !extraId.isBlank()) {
                b.provide(extraId);
            }
        }

        bindModsScalar(primary, b);
        bindTopLevel(root, b);
        bindMixinsAndAt(root, b);
        bindNestedJars(root, b);
        parseDependencies(b, root, modId);

        if (entrypoint != null && !entrypoint.isBlank()) {
            b.entrypoint(entrypoint);
        }
        return b.build();
    }

    @SuppressWarnings("unchecked")
    private static void bindModsScalar(Map<String, Object> mods, ModMetadata.Builder b) {
        b.iconPath(firstNonEmpty(mods, "icon", "logoFile"));
        b.license(asString(mods.get("license")));
        b.credits(asStringOrDefault(mods.get("credits"), ""));
        b.updateJsonUrl(asStringOrDefault(firstNonEmpty(mods, "updateJSONURL", "updateJsonUrl"), ""));
    }

    @SuppressWarnings("unchecked")
    private static void bindTopLevel(Map<String, Object> root, ModMetadata.Builder b) {
        b.issueTrackerUrl(asStringOrDefault(root.get("issueTrackerURL"), ""));
        // NeoForge mods.toml 无标准 AW 字段；兼容读取 Fabric 风格自定义键 accessWidener，缺失即留空。
        b.accessWidener(firstNonEmpty(root, "accessWidener", "accessWidenerPath"));
        for (String flag : asStringList(root.get("featureFlags"))) {
            b.featureFlag(flag);
        }
        for (String ext : asStringList(root.get("enumExtensions"))) {
            b.enumExtension(ext);
        }
    }

    @SuppressWarnings("unchecked")
    private static void bindMixinsAndAt(Map<String, Object> root, ModMetadata.Builder b) {
        Object mixins = root.get("mixins");
        if (mixins instanceof List) {
            for (Object entry : (List<Object>) mixins) {
                if (entry instanceof Map) {
                    String config = asString(((Map<String, Object>) entry).get("config"));
                    if (config != null) {
                        b.mixin(config);
                    }
                } else {
                    b.mixin(asString(entry));
                }
            }
        }
        Object ats = root.get("accessTransformers");
        if (ats instanceof List) {
            for (Object entry : (List<Object>) ats) {
                if (entry instanceof Map) {
                    String file = asString(((Map<String, Object>) entry).get("file"));
                    if (file != null) {
                        b.accessTransformer(file);
                    }
                } else {
                    b.accessTransformer(asString(entry));
                }
            }
        }
    }

    /**
     * 绑定顶层 {@code jars} 数组（内嵌 jar 依赖）；条目为对象取 {@code file}，否则按纯字符串。
     * 空段/非法条目留痕跳过，不抛错。
     */
    @SuppressWarnings("unchecked")
    private static void bindNestedJars(Map<String, Object> root, ModMetadata.Builder b) {
        Object jars = root.get("jars");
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
            // 形如 "{ ... }" 的内嵌表在 TOML 解析器未建模时退化为原始串，按非法条目跳过，不挂脏路径。
            if (path != null && !path.isBlank() && !path.trim().startsWith("{")) {
                b.nestedJar(path.trim());
            }
        }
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
            // side 取值 BOTH/CLIENT/SERVER，缺省 BOTH；解析进依赖模型（侧别阻断链路待复核）
            b.dependSide(depId, asString(dep.get("side")));
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> modsTables(Map<String, Object> root) {
        Object mods = root.get("mods");
        if (mods instanceof List) {
            List<Map<String, Object>> out = new java.util.ArrayList<>();
            for (Object o : (List<Object>) mods) {
                if (o instanceof Map) {
                    out.add((Map<String, Object>) o);
                }
            }
            return out;
        }
        return java.util.Collections.emptyList();
    }

    private static ModSide resolveSide(String environment) {
        if ("client".equalsIgnoreCase(environment)) {
            return ModSide.CLIENT;
        }
        if ("server".equalsIgnoreCase(environment)) {
            return ModSide.SERVER;
        }
        return ModSide.MAIN;
    }

    private static String firstNonEmpty(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            String value = asString(map.get(key));
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<String> asStringList(Object value) {
        List<String> out = new java.util.ArrayList<>();
        if (value instanceof List) {
            for (Object o : (List<Object>) value) {
                String s = asString(o);
                if (s != null && !s.isBlank()) {
                    out.add(s);
                }
            }
        } else {
            String s = asString(value);
            if (s != null && !s.isBlank()) {
                out.add(s);
            }
        }
        return out;
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String asStringOrDefault(Object value, String fallback) {
        String s = asString(value);
        return (s == null || s.isBlank()) ? fallback : s;
    }
}
