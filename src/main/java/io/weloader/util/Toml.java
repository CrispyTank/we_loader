package io.weloader.util;

import io.weloader.exception.ModParseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 手写极简 TOML 子集解析器（零外部依赖）。
 *
 * <p>支持：普通键值对（字符串 / 整数 / 布尔 / 字符串数组）、单行注释、
 * 普通表 {@code [table]}、数组表 {@code [[table]]}。足以解析
 * {@code neoforge.mods.toml} / {@code mods.toml} 元数据。</p>
 */
public final class Toml {

    private final List<String> lines;
    private final Map<String, Object> root = new LinkedHashMap<>();

    private Toml(String text) {
        this.lines = splitLines(text);
    }

    /**
     * 解析 TOML 文本为嵌套 Map。
     *
     * @param toml TOML 文本
     * @return 解析结果 Map
     * @throws ModParseException 文本不是合法 TOML 子集
     */
    public static Map<String, Object> parse(String toml) {
        if (toml == null || toml.isBlank()) {
            throw new ModParseException("TOML 内容为空");
        }
        Toml parser = new Toml(toml);
        parser.run();
        return parser.root;
    }

    @SuppressWarnings("unchecked")
    private void run() {
        Map<String, Object> current = root;
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            String line = stripComment(raw).trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[[") && line.endsWith("]]")) {
                String key = line.substring(2, line.length() - 2).trim();
                List<Map<String, Object>> list = ensureArrayTable(root, key);
                Map<String, Object> table = new LinkedHashMap<>();
                list.add(table);
                current = table;
            } else if (line.startsWith("[") && line.endsWith("]")) {
                String key = line.substring(1, line.length() - 1).trim();
                current = ensureTable(root, key);
            } else if (line.contains("=")) {
                int eq = line.indexOf('=');
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                current.put(key, parseValue(value));
            } else {
                throw new ModParseException("TOML 第 " + (i + 1) + " 行无法解析: " + raw);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> ensureArrayTable(Map<String, Object> map, String key) {
        Object existing = map.get(key);
        if (existing == null) {
            List<Map<String, Object>> list = new ArrayList<>();
            map.put(key, list);
            return list;
        }
        if (!(existing instanceof List)) {
            throw new ModParseException("TOML 键 " + key + " 与数组表类型冲突");
        }
        return (List<Map<String, Object>>) existing;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ensureTable(Map<String, Object> map, String key) {
        Object existing = map.get(key);
        if (existing == null) {
            Map<String, Object> table = new LinkedHashMap<>();
            map.put(key, table);
            return table;
        }
        if (!(existing instanceof Map)) {
            throw new ModParseException("TOML 键 " + key + " 与表类型冲突");
        }
        return (Map<String, Object>) existing;
    }

    private Object parseValue(String value) {
        if (value.startsWith("[") && value.endsWith("]")) {
            String inner = value.substring(1, value.length() - 1).trim();
            List<Object> list = new ArrayList<>();
            if (!inner.isEmpty()) {
                String[] parts = inner.split(",");
                for (String part : parts) {
                    list.add(parseScalar(part.trim()));
                }
            }
            return list;
        }
        return parseScalar(value);
    }

    private Object parseScalar(String value) {
        if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
            return value.substring(1, value.length() - 1);
        }
        if ("true".equals(value) || "false".equals(value)) {
            return Boolean.valueOf(value);
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException ignored) {
            // 落到字符串
        }
        return value;
    }

    private String stripComment(String line) {
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inString = !inString;
            } else if (c == '#' && !inString) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private List<String> splitLines(String text) {
        List<String> list = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                list.add(sb.toString());
                sb.setLength(0);
            } else if (c != '\r') {
                sb.append(c);
            }
        }
        list.add(sb.toString());
        return list;
    }
}
