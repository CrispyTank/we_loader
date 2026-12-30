package io.weloader.resolve.mapping;

import io.weloader.exception.ModParseException;

/**
 * Fabric intermediary tiny v2 文本解析器（仅解析文本，不接触真实映射 blob）。
 *
 * <p>支持的行格式（与本仓库既有接缝对齐的最小子集）：</p>
 * <ul>
 *   <li>头行：{@code tiny 2 0 official intermediary}；</li>
 *   <li>类行：{@code c &lt;official/obf&gt; &lt;intermediary&gt;}；</li>
 *   <li>字段行：{@code f &lt;descriptor&gt; &lt;official&gt; &lt;intermediary&gt;}，缩进到所属类行之下；</li>
 *   <li>方法行：{@code m &lt;descriptor&gt; &lt;official&gt; &lt;intermediary&gt;}，缩进到所属类行之下。</li>
 * </ul>
 *
 * <p>解析边界：真实映射 blob（minecraft 映射数据）运行时从本地 mc-sdk 路径加载，
 * 不随源码/产物再分发，仓库内也不放置任何真实 MC 映射样本；本解析器只处理调用方
 * 给定的文本。三向 join（intermediary → obf → named）中 named 联接属运行时数据边界，
 * 本实现只负责 intermediary ↔ obf 段。</p>
 */
public final class TinyV2Parser {

    private TinyV2Parser() {
    }

    /**
     * 解析 tiny v2 文本。
     *
     * @param text tiny v2 文本（非空）
     * @return 解析后的映射模型
     * @throws ModParseException 头行非法、行类型未知、字段/方法缺少所属类或字段数不符
     */
    public static TinyMappings parse(String text) {
        if (text == null || text.isBlank()) {
            throw new ModParseException("tiny v2 映射文本为空");
        }
        TinyMappings mappings = new TinyMappings();
        String[] lines = text.split("\r?\n");
        boolean headerSeen = false;
        String currentClassOfficial = null;

        for (int i = 0; i < lines.length; i++) {
            String raw = lines[i];
            String trimmed = raw.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            boolean indented = raw.length() != raw.stripLeading().length();
            String[] tokens = trimmed.split("\\s+");

            if (!headerSeen) {
                headerSeen = parseHeader(tokens, i + 1);
                continue;
            }

            String tag = tokens[0];
            switch (tag) {
                case "c":
                    if (tokens.length != 3) {
                        throw new ModParseException("第 " + (i + 1) + " 行类行格式非法: 期望 c <official> <intermediary>");
                    }
                    currentClassOfficial = tokens[1];
                    mappings.putClass(tokens[1], tokens[2]);
                    break;
                case "f":
                case "m":
                    if (!indented || currentClassOfficial == null) {
                        throw new ModParseException("第 " + (i + 1) + " 行 " + tag
                                + " 行缺少所属类（须缩进到对应类行之下）");
                    }
                    if (tokens.length != 4) {
                        throw new ModParseException("第 " + (i + 1) + " 行 " + tag
                                + " 行格式非法: 期望 " + tag + " <descriptor> <official> <intermediary>");
                    }
                    if (tag.equals("f")) {
                        mappings.putField(currentClassOfficial, tokens[1], tokens[2], tokens[3]);
                    } else {
                        mappings.putMethod(currentClassOfficial, tokens[1], tokens[2], tokens[3]);
                    }
                    break;
                default:
                    throw new ModParseException("第 " + (i + 1) + " 行未知 tiny v2 行类型: \"" + tag + "\"");
            }
        }

        if (!headerSeen) {
            throw new ModParseException("tiny v2 文本缺少合法头行");
        }
        return mappings;
    }

    private static boolean parseHeader(String[] tokens, int lineNo) {
        if (tokens.length < 2 || !"tiny".equals(tokens[0]) || !"2".equals(tokens[1])) {
            throw new ModParseException("第 " + lineNo + " 行未知头行: 期望 tiny 2 0 official intermediary");
        }
        if (tokens.length != 5) {
            throw new ModParseException("第 " + lineNo + " 行头行命名空间数量非法: 期望两个命名空间");
        }
        return true;
    }
}
