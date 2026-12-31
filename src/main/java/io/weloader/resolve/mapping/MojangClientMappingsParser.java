package io.weloader.resolve.mapping;

import io.weloader.exception.ModParseException;

/**
 * Mojang ProGuard 风格 client-mappings.txt 文本解析器（仅解析文本，不接触真实映射 blob）。
 *
 * <p>支持的最小行格式（与本地 mc-sdk {@code 1.20.1/client-mappings.txt} 对齐）：</p>
 * <ul>
 *   <li>注释行：{@code #} 开头，跳过；空行跳过；</li>
 *   <li>类行（无缩进）：{@code <named FQN> -> <obf>:}，点分 named，obf 为单段内部名；</li>
 *   <li>字段行（缩进到类行之下）：可选 {@code <line>:<line>:} 行号前缀，
 *       {@code <type> <named> -> <obf>}；</li>
 *   <li>方法行（缩进到类行之下）：可选行号前缀，
 *       {@code <retType> <named>(<params>) -> <obf>}。</li>
 * </ul>
 *
 * <p>解析边界：真实映射 blob 运行时从本地 mc-sdk 路径加载，不随源码/产物再分发，仓库内
 * 不放置任何真实 MC 映射样本；本解析器只处理调用方给定的文本。成员类型名到 JVM 描述符的
 * 换算属 C 类缺口，成员表按所属类作用域尽力提取原始签名文本，不接入成员名翻译链路。</p>
 */
public final class MojangClientMappingsParser {

    private MojangClientMappingsParser() {
    }

    /**
     * 解析 client-mappings.txt 文本。
     *
     * @param text 映射文本（非空）
     * @return 解析后的 named 映射模型
     * @throws ModParseException 文本为空
     */
    public static NamedMappings parse(String text) {
        if (text == null || text.isBlank()) {
            throw new ModParseException("client-mappings 文本为空");
        }
        NamedMappings mappings = new NamedMappings();
        String[] lines = text.split("\r?\n");
        String currentOwnerObf = null;

        for (int i = 0; i < lines.length; i++) {
            String raw = lines[i];
            if (raw.isBlank()) {
                continue;
            }
            if (raw.stripLeading().startsWith("#")) {
                continue;
            }
            boolean indented = raw.length() != raw.stripLeading().length();
            String line = raw.strip();

            if (!indented) {
                // 类行：<named FQN> -> <obf>:
                int arrow = line.indexOf(" -> ");
                if (arrow < 0 || !line.endsWith(":")) {
                    // 非类行的顶层杂散行：跳过，不抛错（容错解析）
                    continue;
                }
                String named = line.substring(0, arrow).trim();
                String obf = line.substring(arrow + 4, line.length() - 1).trim();
                currentOwnerObf = obf;
                mappings.putClass(obf, named);
            } else {
                parseMember(line, currentOwnerObf, mappings);
            }
        }
        return mappings;
    }

    /**
     * 解析成员行（字段 / 方法）；当前所属类为空或行格式无法识别时静默跳过。
     */
    private static void parseMember(String line, String ownerObf, NamedMappings mappings) {
        if (ownerObf == null) {
            return;
        }
        // 去掉可选行号前缀 <start>:<end>:
        String body = stripLineNumberPrefix(line);
        int arrow = body.indexOf(" -> ");
        if (arrow < 0) {
            return;
        }
        String left = body.substring(0, arrow).trim();
        String obfName = body.substring(arrow + 4).trim();

        int paren = left.indexOf('(');
        if (paren >= 0) {
            // 方法：<retType> <named>(<params>)
            String beforeParen = left.substring(0, paren).trim();
            int lastSpace = beforeParen.lastIndexOf(' ');
            if (lastSpace < 0) {
                return;
            }
            String retType = beforeParen.substring(0, lastSpace).trim();
            String namedName = beforeParen.substring(lastSpace + 1).trim();
            String params = betweenParens(left);
            String rawSignature = retType + "(" + params + ")";
            mappings.putMethod(ownerObf, rawSignature, obfName, namedName);
        } else {
            // 字段：<type> <named>
            int lastSpace = left.lastIndexOf(' ');
            if (lastSpace < 0) {
                return;
            }
            String type = left.substring(0, lastSpace).trim();
            String namedName = left.substring(lastSpace + 1).trim();
            mappings.putField(ownerObf, type, obfName, namedName);
        }
    }

    /** 去掉形如 {@code 12:13:} 的行号前缀（无则原样返回）。 */
    private static String stripLineNumberPrefix(String line) {
        String s = line;
        int colon = s.indexOf(':');
        if (colon > 0 && s.substring(0, colon).chars().allMatch(Character::isDigit)) {
            int second = s.indexOf(':', colon + 1);
            if (second > 0 && s.substring(colon + 1, second).chars().allMatch(Character::isDigit)) {
                s = s.substring(second + 1).trim();
            }
        }
        return s;
    }

    private static String betweenParens(String left) {
        int open = left.indexOf('(');
        int close = left.lastIndexOf(')');
        if (open < 0 || close < 0 || close <= open) {
            return "";
        }
        return left.substring(open + 1, close).trim();
    }
}
