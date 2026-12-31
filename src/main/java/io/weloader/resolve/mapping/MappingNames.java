package io.weloader.resolve.mapping;

import java.util.regex.Pattern;

/**
 * intermediary 内部名 / JVM 描述符 / 泛型签名文本翻译的共享工具。
 *
 * <p>字节码访客（常量池重写）、反射边界（总线扫描 / 实例化）与 Mixin 目标解析统一走本类的
 * 名字翻译入口；未命中一律保留原名，不抛裸异常。本工具只做文本层面的 intermediary ↔ obf
 * 段换算，不持有真实 MC 映射数据。</p>
 *
 * <p>命名段边界：intermediary → named → obf 三向联接的 named↔obf 段不在本类覆盖。</p>
 *
 * <p>解析覆盖（C7）：嵌套 / 带类型实参的对象引用 {@code Lowner<TypeArgs>;}、内部类
 * {@code Lowner$Inner;}、泛型签名形参表 {@code <T extends Bound>}、通配符上 / 下界
 * {@code +L...;} / {@code -L...;} 与 {@code *}；类型实参角括号内的 intermediary 引用一并命中。
 * 数组 {@code [}、原始类型、类型变量 {@code T} 原样保留。</p>
 */
final class MappingNames {

    /**
     * intermediary 内部名形态：{@code net/minecraft[/<包段>]/class_<数字>}（含内部类
     * {@code $class_<数字>} 后缀）。
     */
    private static final Pattern INTERMEDIARY_INTERNAL = Pattern.compile(
            "net/minecraft(/[a-z0-9_]+)*/class_\\d+(\\$[A-Za-z0-9_]+)*");

    private MappingNames() {
    }

    /**
     * 判断内部名（斜杠形式）是否为 intermediary MC 类名。
     *
     * @param internal 内部名
     * @return null / 空白或非 intermediary 形态返回 false
     */
    static boolean isIntermediary(String internal) {
        if (internal == null || internal.isBlank()) {
            return false;
        }
        return INTERMEDIARY_INTERNAL.matcher(internal).matches();
    }

    /**
     * intermediary 内部名 → obf 内部名；非 intermediary、resolver 为空或未命中时保留原名。
     *
     * @param resolver 映射解析器；null 按恒等处理
     * @param internal 内部名（斜杠形式）
     * @return obf 内部名或原名
     */
    static String translateInternal(IntermediaryResolver resolver, String internal) {
        if (internal == null || internal.isBlank() || !isIntermediary(internal)) {
            return internal;
        }
        if (resolver == null) {
            return internal;
        }
        String obf = resolver.intermediaryToObf(internal);
        return obf == null ? internal : obf;
    }

    /**
     * 翻译 JVM 字段 / 方法描述符内引用的 intermediary 类名；数组、原始类型、括号与返回类型
     * 原样保留，对象类型 {@code L<internal>;} 内的内部名经 {@link #translateInternal} 换算。
     * 数组元素类型（{@code [L...;}）、内部类（{@code Owner$Inner} 位于 {@code L...;} 内）
     * 与带类型实参的对象引用（{@code Lowner<TypeArgs>;}）一并覆盖。
     *
     * @param resolver 映射解析器；null 按恒等处理
     * @param descriptor 字段或方法描述符
     * @return 描述符文本；入参为 null / 空时原样返回
     */
    static String translateDescriptor(IntermediaryResolver resolver, String descriptor) {
        if (descriptor == null || descriptor.isEmpty()) {
            return descriptor;
        }
        return new Scanner(resolver, descriptor, false).translate();
    }

    /**
     * 翻译泛型签名（Signature）内对象引用 {@code L<internal>;} 的 intermediary 类名；
     * 类型变量、通配符、类型实参角括号按语法保留，形参表边界与通配符上 / 下界内的类名一并换算。
     *
     * <p>尽力覆盖：签名内对象引用仍以 {@code L...;} 出现，按描述符同一套递归扫描换算；
     * 解析器对畸形文本保持容错，未命中恒等保留，不抛裸异常。</p>
     *
     * @param resolver 映射解析器；null 按恒等处理
     * @param signature 类 / 字段 / 方法泛型签名
     * @return 签名文本；入参为 null / 空时原样返回
     */
    static String translateSignature(IntermediaryResolver resolver, String signature) {
        if (signature == null || signature.isEmpty()) {
            return signature;
        }
        return new Scanner(resolver, signature, true).translate();
    }

    // ------------------------------------------------------------------
    // 泛型感知递归扫描器
    // ------------------------------------------------------------------

    /**
     * 递归下降扫描器：按 JVM 描述符 / 签名文法逐 token 走查，对象引用内的 intermediary 内部名
     * 经 {@link #translateInternal} 换算；其余字符（标点、原始类型、类型变量、通配符星号）
     * 原样回写。任何下标越界 / 结构异常都按容错路径退出，不抛出裸异常。
     */
    private static final class Scanner {

        private final IntermediaryResolver resolver;
        private final String text;
        private final boolean signature;
        private final StringBuilder out = new StringBuilder();
        private int i;
        private final int n;

        private Scanner(IntermediaryResolver resolver, String text, boolean signature) {
            this.resolver = resolver;
            this.text = text;
            this.signature = signature;
            this.n = text.length();
        }

        private String translate() {
            try {
                // 签名开头允许泛型形参表 {@code <T extends ...>}；描述符不以 '<' 开头。
                if (signature && peek() == '<') {
                    parseFormalTypeParams();
                }
                while (i < n) {
                    char c = peek();
                    if (isTypeStart(c)) {
                        parseType();
                    } else {
                        out.append(c);
                        i++;
                    }
                }
            } catch (RuntimeException ignored) {
                // 容错：解析中途异常时回退到原文，避免裸异常冒泡到类加载主线程。
                return text;
            }
            return out.toString();
        }

        private static boolean isTypeStart(char c) {
            return c == 'L' || c == 'T' || c == '[';
        }

        private char peek() {
            return i < n ? text.charAt(i) : '\0';
        }

        private void parseType() {
            char c = peek();
            if (c == '[') {
                out.append('[');
                i++;
                parseType();
                return;
            }
            if (c == 'T') {
                // 类型变量引用：{@code T<name>;}，原样保留。
                out.append('T');
                i++;
                consumeIdentifier();
                if (peek() == ';') {
                    out.append(';');
                    i++;
                }
                return;
            }
            if (c == 'L') {
                parseObjectType();
            } else {
                // 原始类型 / 标点等单字符，原样回写。
                out.append(c);
                i++;
            }
        }

        /** 解析对象类型 {@code Lowner(<TypeArgs>)?;}。 */
        private void parseObjectType() {
            out.append('L');
            i++;
            int start = i;
            while (i < n) {
                char ch = text.charAt(i);
                if (ch == ';' || ch == '<') {
                    break;
                }
                i++;
            }
            String owner = text.substring(start, i);
            out.append(translateInternal(resolver, owner));

            if (peek() == '<') {
                out.append('<');
                i++;
                parseTypeArguments();
                if (peek() == '>') {
                    out.append('>');
                    i++;
                }
            }
            if (peek() == ';') {
                out.append(';');
                i++;
            }
        }

        /** 解析 {@code <...>} 内的类型实参列表（含通配符上下界）。 */
        private void parseTypeArguments() {
            while (i < n) {
                char c = peek();
                if (c == '*') {
                    out.append('*');
                    i++;
                } else if (c == '+' || c == '-') {
                    out.append(c);
                    i++;
                    parseType();
                } else {
                    parseType();
                }
                if (peek() == ',') {
                    out.append(',');
                    i++;
                } else {
                    break;
                }
            }
        }

        /** 解析签名开头的泛型形参表 {@code <T extends Bound, U extends Bound>}。 */
        private void parseFormalTypeParams() {
            out.append('<');
            i++;
            while (i < n) {
                // 形参名标识符
                consumeIdentifier();
                // 类bound 与接口 bound：每个 bound 前导 ':'；bound 可以为空（裸 ':'）。
                while (peek() == ':') {
                    out.append(':');
                    i++;
                    if (isTypeStart(peek())) {
                        parseType();
                    }
                }
                if (peek() == '>') {
                    out.append('>');
                    i++;
                    return;
                }
                if (peek() == ',') {
                    out.append(',');
                    i++;
                }
            }
        }

        /** 消费一个 Java 标识符字符段（字母 / 数字 / 下划线 / 美元符），原样回写。 */
        private void consumeIdentifier() {
            int start = i;
            while (i < n) {
                char ch = text.charAt(i);
                if (Character.isJavaIdentifierPart(ch)) {
                    i++;
                } else {
                    break;
                }
            }
            out.append(text, start, i);
        }
    }
}
