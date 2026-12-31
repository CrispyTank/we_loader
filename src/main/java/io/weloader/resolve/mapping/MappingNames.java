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
     *
     * @param resolver 映射解析器；null 按恒等处理
     * @param descriptor 字段或方法描述符
     * @return 描述符文本；入参为 null / 空时原样返回
     */
    static String translateDescriptor(IntermediaryResolver resolver, String descriptor) {
        if (descriptor == null || descriptor.isEmpty()) {
            return descriptor;
        }
        StringBuilder out = new StringBuilder(descriptor.length());
        int i = 0;
        int n = descriptor.length();
        while (i < n) {
            char c = descriptor.charAt(i);
            if (c == 'L') {
                int semi = descriptor.indexOf(';', i);
                if (semi < 0) {
                    // 畸形描述符：剩余原样保留，不抛异常
                    out.append(descriptor.substring(i));
                    break;
                }
                String internal = descriptor.substring(i + 1, semi);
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
