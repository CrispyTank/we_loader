package io.weloader.core.aw;

import io.weloader.exception.ModParseException;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code .accesswidener} 文本解析器。
 *
 * <p>自研兼容实现：解析头行（{@code accessWidener v2 <namespace>}）与类/字段/方法条目；
 * 坏行（token 数不符、未知访问器/类型、成员名或描述符缺失）抛 {@link ModParseException}。
 * 解析结果存为 {@link AccessWidenerModel}，不做字节码改写。</p>
 */
public final class AccessWidenerParser {

    private AccessWidenerParser() {
    }

    /**
     * 解析访问加宽文本。
     *
     * @param text 文件全文
     * @return 解析模型
     * @throws ModParseException 存在坏行或非法条目时抛出
     */
    public static AccessWidenerModel parse(String text) {
        if (text == null || text.isBlank()) {
            return new AccessWidenerModel("named", List.of());
        }
        String[] lines = text.split("\r\n|\r|\n");
        List<AccessWidenerEntry> entries = new ArrayList<>();
        String namespace = "named";
        boolean headerSeen = false;

        for (int i = 0; i < lines.length; i++) {
            String raw = lines[i].trim();
            if (raw.isEmpty() || raw.startsWith("#")) {
                continue;
            }
            String[] tokens = raw.split("\\s+");
            if (!headerSeen) {
                if (tokens.length != 3 || !"accessWidener".equals(tokens[0])) {
                    throw new ModParseException("访问加宽头行非法（第 " + (i + 1) + " 行）: " + raw);
                }
                namespace = AccessWidenerModel.normalizeNamespace(tokens[2]);
                headerSeen = true;
                continue;
            }
            entries.add(parseEntry(tokens, i + 1, raw));
        }
        if (!headerSeen) {
            throw new ModParseException("访问加宽文件缺少 accessWidener 头行");
        }
        return new AccessWidenerModel(namespace, entries);
    }

    private static AccessWidenerEntry parseEntry(String[] tokens, int lineNo, String raw) {
        if (tokens.length < 2) {
            throw new ModParseException("访问加宽条目 token 不足（第 " + lineNo + " 行）: " + raw);
        }
        AccessWidenerEntry.Accessor accessor;
        AccessWidenerEntry.TargetType type;
        try {
            accessor = AccessWidenerEntry.Accessor.from(tokens[0]);
            type = AccessWidenerEntry.TargetType.from(tokens[1]);
        } catch (IllegalArgumentException e) {
            throw new ModParseException("访问加宽条目非法（第 " + lineNo + " 行）: " + e.getMessage(), e);
        }
        switch (type) {
            case CLASS -> {
                if (tokens.length != 3 || tokens[2].isBlank()) {
                    throw new ModParseException("类条目需 owner（第 " + lineNo + " 行）: " + raw);
                }
                return new AccessWidenerEntry(accessor, type, tokens[2], null, null);
            }
            case FIELD, METHOD -> {
                if (tokens.length != 5 || tokens[2].isBlank() || tokens[3].isBlank()
                        || tokens[4].isBlank()) {
                    throw new ModParseException("成员条目需 owner/name/descriptor（第 " + lineNo + " 行）: " + raw);
                }
                return new AccessWidenerEntry(accessor, type, tokens[2], tokens[3], tokens[4]);
            }
            default -> throw new ModParseException("未知目标类型（第 " + lineNo + " 行）: " + raw);
        }
    }
}
