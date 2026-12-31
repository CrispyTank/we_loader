package io.weloader.resolve.mapping;

import java.util.regex.Pattern;

/**
 * intermediary 内部名 / JVM 描述符文本翻译的共享工具。
 *
 * <p>字节码访客（常量池重写）、反射边界（总线扫描 / 实例化）与 Mixin 目标解析统一走本类的
 * 名字翻译入口；未命中一律保留原名，不抛裸异常。本工具只做文本层面的 intermediary ↔ obf
 * 段换算，不持有真实 MC 映射数据。</p>
 *
 * <p>命名段边界：intermediary → named → obf 三向联接的 named↔obf 段不在本类覆盖。</p>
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
     * 数组元素类型（{@code [L...;}）与内部类（{@code Owner$Inner} 位于 {@code L...;} 内）
     * 一并覆盖。
     *
     * @param resolver 映射解析器；null 按恒等处理
     * @param descriptor 字段或方法描述符
     * @return 描述符文本；入参为 null / 空时原样返回
     */
    static String translateDescriptor(IntermediaryResolver resolver, String descriptor) {
        return translateObjectRefs(resolver, descriptor);
    }

    /**
     * 翻译泛型签名（Signature）内对象引用 {@code L<internal>;} 的 intermediary 类名；
     * 类型变量、通配符、类型实参角括号等原样保留。尽力覆盖：签名内对象引用仍以 {@code L...;}
     * 出现，按描述符同一套 token 扫描换算。
     *
     * <p>C 类缺口：签名形参表（{@code <T extends ...>}）边界、通配符上界 / 下界内的复杂类型
     * 未能逐 token 校验；离线合成字节码只回读对象引用换算结果。</p>
     *
     * @param resolver 映射解析器；null 按恒等处理
     * @param signature 类 / 字段 / 方法泛型签名
     * @return 签名文本；入参为 null / 空时原样返回
     */
    static String translateSignature(IntermediaryResolver resolver, String signature) {
        if (signature == null || signature.isEmpty()) {
            return signature;
        }
        return translateObjectRefs(resolver, signature);
    }

    /**
     * 扫描文本中所有 {@code L<internal>;} 对象引用并换算内部名；其余字符原样保留。
     * 描述符与泛型签名共用。
     */
    private static String translateObjectRefs(IntermediaryResolver resolver, String text) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        int n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            if (c == 'L') {
                int semi = text.indexOf(';', i);
                if (semi < 0) {
                    out.append(text.substring(i));
                    break;
                }
                String internal = text.substring(i + 1, semi);
                out.append('L').append(translateInternal(resolver, internal)).append(';');
                i = semi + 1;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
