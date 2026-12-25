package io.weloader.util;

import io.weloader.exception.ModParseException;

/**
 * 参数与元数据校验工具。
 */
public final class Validate {

    private Validate() {
    }

    /**
     * 校验字符串非空白，否则抛出 {@link ModParseException}。
     *
     * @param value  待校验字符串
     * @param field  字段名（用于错误信息）
     * @param modId  关联模组 id
     * @return 原始字符串（去除首尾空白）
     */
    public static String requireNonBlank(String value, String field, String modId) {
        if (value == null || value.isBlank()) {
            throw new ModParseException("模组 [" + modId + "] 缺少必填字段: " + field);
        }
        return value.trim();
    }

    /**
     * 校验对象非空，否则抛出 {@link ModParseException}。
     *
     * @param value 待校验对象
     * @param field 字段名
     * @param modId 关联模组 id
     */
    public static void requireNonNull(Object value, String field, String modId) {
        if (value == null) {
            throw new ModParseException("模组 [" + modId + "] 缺少必填字段: " + field);
        }
    }
}
