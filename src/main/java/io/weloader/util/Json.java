package io.weloader.util;

import io.weloader.exception.ModParseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 手写极简 JSON 解析器（零外部依赖）。
 *
 * <p>支持标准 JSON 的对象、数组、字符串（含转义）、数字、布尔值与 null。
 * 输出结构为 {@code Map<String,Object>} / {@code List<Object>} / {@code String} /
 * {@code Double} / {@code Boolean} / {@code null}。仅用于读取模组元数据，不做序列化。</p>
 */
public final class Json {

    private final String text;
    private int pos;

    private Json(String text) {
        this.text = text;
        this.pos = 0;
    }

    /**
     * 解析 JSON 文本为对象树。
     *
     * @param json JSON 文本
     * @return 解析结果（Map 或 List）
     * @throws ModParseException 文本不是合法 JSON
     */
    public static Object parse(String json) {
        if (json == null || json.isBlank()) {
            throw new ModParseException("JSON 内容为空");
        }
        Json parser = new Json(json);
        parser.skipWhitespace();
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (parser.pos < parser.text.length()) {
            throw new ModParseException("JSON 存在多余内容，起始位置: " + parser.pos);
        }
        return value;
    }

    private Object parseValue() {
        skipWhitespace();
        if (pos >= text.length()) {
            throw new ModParseException("JSON 意外结束");
        }
        char c = text.charAt(pos);
        switch (c) {
            case '{':
                return parseObject();
            case '[':
                return parseArray();
            case '"':
                return parseString();
            case 't':
                expectLiteral("true");
                return Boolean.TRUE;
            case 'f':
                expectLiteral("false");
                return Boolean.FALSE;
            case 'n':
                expectLiteral("null");
                return null;
            default:
                return parseNumber();
        }
    }

    private Map<String, Object> parseObject() {
        Map<String, Object> map = new LinkedHashMap<>();
        pos++; // 跳过 '{'
        skipWhitespace();
        if (peek() == '}') {
            pos++;
            return map;
        }
        while (true) {
            skipWhitespace();
            String key = parseString();
            skipWhitespace();
            expectChar(':');
            Object value = parseValue();
            map.put(key, value);
            skipWhitespace();
            char c = peek();
            if (c == ',') {
                pos++;
                continue;
            }
            if (c == '}') {
                pos++;
                break;
            }
            throw new ModParseException("JSON 对象内非法字符: '" + c + "'，位置 " + pos);
        }
        return map;
    }

    private List<Object> parseArray() {
        List<Object> list = new ArrayList<>();
        pos++; // 跳过 '['
        skipWhitespace();
        if (peek() == ']') {
            pos++;
            return list;
        }
        while (true) {
            list.add(parseValue());
            skipWhitespace();
            char c = peek();
            if (c == ',') {
                pos++;
                continue;
            }
            if (c == ']') {
                pos++;
                break;
            }
            throw new ModParseException("JSON 数组内非法字符: '" + c + "'，位置 " + pos);
        }
        return list;
    }

    private String parseString() {
        expectChar('"');
        StringBuilder sb = new StringBuilder();
        while (pos < text.length()) {
            char c = text.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\') {
                if (pos >= text.length()) {
                    throw new ModParseException("JSON 字符串转义意外结束");
                }
                char esc = text.charAt(pos++);
                switch (esc) {
                    case '"':
                    case '\\':
                    case '/':
                        sb.append(esc);
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (pos + 4 > text.length()) {
                            throw new ModParseException("JSON Unicode 转义不完整");
                        }
                        String hex = text.substring(pos, pos + 4);
                        sb.append((char) Integer.parseInt(hex, 16));
                        pos += 4;
                        break;
                    default:
                        throw new ModParseException("JSON 非法转义字符: \\" + esc);
                }
            } else {
                sb.append(c);
            }
        }
        throw new ModParseException("JSON 字符串未闭合");
    }

    private Object parseNumber() {
        int start = pos;
        while (pos < text.length()) {
            char c = text.charAt(pos);
            if (Character.isDigit(c) || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                pos++;
            } else {
                break;
            }
        }
        String token = text.substring(start, pos);
        try {
            return Double.valueOf(token);
        } catch (NumberFormatException e) {
            throw new ModParseException("JSON 数字非法: " + token, e);
        }
    }

    private void expectLiteral(String literal) {
        if (!text.startsWith(literal, pos)) {
            throw new ModParseException("JSON 字面量非法，期望 " + literal + "，位置 " + pos);
        }
        pos += literal.length();
    }

    private void expectChar(char c) {
        if (peek() != c) {
            throw new ModParseException("JSON 期望字符 '" + c + "'，位置 " + pos);
        }
        pos++;
    }

    private char peek() {
        if (pos >= text.length()) {
            throw new ModParseException("JSON 意外结束，位置 " + pos);
        }
        return text.charAt(pos);
    }

    private void skipWhitespace() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
            pos++;
        }
    }

    /**
     * 安全地把 Object 转为字符串，null 转为 null。
     *
     * @param value 原始值
     * @return 字符串形式
     */
    public static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
