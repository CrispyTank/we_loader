package net.fabricmc.loader.api.metadata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 自定义元数据值。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.CustomValue}。
 *
 * <p>自研兼容实现：包装解析后的原始值（对象/数组/字符串/数字/布尔/空），
 * 按类型提供安全访问位；类型不符返回默认值，不抛异常。</p>
 */
public final class CustomValue {

    /** 取值类型。 */
    public enum CvType {
        /** 对象。 */
        OBJECT,
        /** 数组。 */
        ARRAY,
        /** 字符串。 */
        STRING,
        /** 数字。 */
        NUMBER,
        /** 布尔。 */
        BOOLEAN,
        /** 空。 */
        NULL
    }

    private final Object raw;
    private final CvType type;

    private CustomValue(Object raw, CvType type) {
        this.raw = raw;
        this.type = type;
    }

    /**
     * 包装解析后的原始值，自动识别类型。
     *
     * @param raw 原始值
     * @return 自定义值
     */
    @SuppressWarnings("unchecked")
    public static CustomValue of(Object raw) {
        if (raw == null) {
            return new CustomValue(null, CvType.NULL);
        }
        if (raw instanceof Map) {
            return new CustomValue(raw, CvType.OBJECT);
        }
        if (raw instanceof List) {
            return new CustomValue(raw, CvType.ARRAY);
        }
        if (raw instanceof Number) {
            return new CustomValue(raw, CvType.NUMBER);
        }
        if (raw instanceof Boolean) {
            return new CustomValue(raw, CvType.BOOLEAN);
        }
        return new CustomValue(String.valueOf(raw), CvType.STRING);
    }

    /**
     * @return 取值类型
     */
    public CvType getType() {
        return type;
    }

    /**
     * @return 对象视图；非对象返回空表
     */
    @SuppressWarnings("unchecked")
    public Map<String, CustomValue> getAsObject() {
        if (type != CvType.OBJECT) {
            return Collections.emptyMap();
        }
        Map<String, Object> map = (Map<String, Object>) raw;
        Map<String, CustomValue> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : map.entrySet()) {
            out.put(e.getKey(), CustomValue.of(e.getValue()));
        }
        return out;
    }

    /**
     * @return 数组视图；非数组返回空表
     */
    @SuppressWarnings("unchecked")
    public List<CustomValue> getAsArray() {
        if (type != CvType.ARRAY) {
            return Collections.emptyList();
        }
        List<CustomValue> out = new ArrayList<>();
        for (Object o : (List<Object>) raw) {
            out.add(CustomValue.of(o));
        }
        return out;
    }

    /**
     * @return 字符串值；非字符串返回空串
     */
    public String getAsString() {
        return type == CvType.STRING ? String.valueOf(raw) : "";
    }

    /**
     * @return 数字值；非数字返回 null
     */
    public Number getAsNumber() {
        return type == CvType.NUMBER ? (Number) raw : null;
    }

    /**
     * @return 布尔值；非布尔返回 false
     */
    public boolean getAsBoolean() {
        return type == CvType.BOOLEAN && Boolean.TRUE.equals(raw);
    }

    /**
     * 对象是否含键。
     *
     * @param key 键
     * @return 是对象且含键返回 true
     */
    public boolean containsKey(String key) {
        return getAsObject().containsKey(key);
    }

    /**
     * 取对象字段。
     *
     * @param key 键
     * @return 字段值；缺失或非对象返回 null
     */
    public CustomValue get(String key) {
        return getAsObject().get(key);
    }

    /**
     * @return 数组长度；非数组返回 0
     */
    public int size() {
        return getAsArray().size();
    }

    /**
     * 取数组元素。
     *
     * @param index 下标
     * @return 元素；越界或非数组返回 null
     */
    public CustomValue get(int index) {
        List<CustomValue> array = getAsArray();
        return index >= 0 && index < array.size() ? array.get(index) : null;
    }
}
