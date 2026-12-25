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
 * <p>支持 {@code [[mods]]} 数组表，取第一条模组记录；入口类由 {@code entrypoint}
 * 键给出，或由主类上的 {@code @Mod} 注解补充识别。</p>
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
        String entrypoint = asString(modsTable.get("entrypoint"));

        ModMetadata.Builder b = new ModMetadata.Builder()
                .source(ModSource.NEOFORGE)
                .id(modId)
                .name(displayName)
                .version(version)
                .authors(authors)
                .side(ModSide.MAIN);
        if (entrypoint != null && !entrypoint.isBlank()) {
            b.entrypoint(entrypoint);
        }
        return b.build();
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
