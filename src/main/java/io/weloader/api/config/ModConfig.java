package io.weloader.api.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 模组配置门面：按命名空间（模组 id）持有一组带默认值的配置项。
 *
 * <p>当前为内存态配置：值在模组实例化后可读写，未对接 MC 配置文件/配置界面
 * （待世界挂接）。类型读取在类型不匹配或缺键时回退到默认值，不抛异常。</p>
 */
public final class ModConfig {

    private final String namespace;
    private final Map<String, ConfigValue<?>> values = new LinkedHashMap<>();

    /**
     * @param namespace 配置命名空间（通常为模组 id）
     */
    public ModConfig(String namespace) {
        this.namespace = namespace == null ? "" : namespace;
    }

    /**
     * @return 配置命名空间
     */
    public String getNamespace() {
        return namespace;
    }

    /**
     * 定义一个字符串配置项（若已存在则保留当前值）。
     *
     * @param key      配置键
     * @param defaultValue 默认值
     * @return 配置项
     */
    public ConfigValue<String> defineString(String key, String defaultValue) {
        return define(key, defaultValue);
    }

    /**
     * 定义一个整数配置项。
     *
     * @param key      配置键
     * @param defaultValue 默认值
     * @return 配置项
     */
    public ConfigValue<Integer> defineInt(String key, int defaultValue) {
        return define(key, defaultValue);
    }

    /**
     * 定义一个布尔配置项。
     *
     * @param key      配置键
     * @param defaultValue 默认值
     * @return 配置项
     */
    public ConfigValue<Boolean> defineBoolean(String key, boolean defaultValue) {
        return define(key, defaultValue);
    }

    @SuppressWarnings("unchecked")
    private <T> ConfigValue<T> define(String key, T defaultValue) {
        ConfigValue<?> existing = values.get(key);
        if (existing != null) {
            return (ConfigValue<T>) existing;
        }
        ConfigValue<T> value = new ConfigValue<>(key, defaultValue);
        values.put(key, value);
        return value;
    }

    /**
     * 读取字符串配置，缺键或类型不符返回默认值。
     *
     * @param key      配置键
     * @param defaultValue 默认值
     * @return 当前值或默认值
     */
    public String getString(String key, String defaultValue) {
        ConfigValue<?> v = values.get(key);
        if (v != null && v.get() instanceof String s) {
            return s;
        }
        return defaultValue;
    }

    /**
     * 读取整数配置，缺键或类型不符返回默认值。
     *
     * @param key      配置键
     * @param defaultValue 默认值
     * @return 当前值或默认值
     */
    public int getInt(String key, int defaultValue) {
        ConfigValue<?> v = values.get(key);
        if (v != null && v.get() instanceof Integer i) {
            return i;
        }
        return defaultValue;
    }

    /**
     * 读取布尔配置，缺键或类型不符返回默认值。
     *
     * @param key      配置键
     * @param defaultValue 默认值
     * @return 当前值或默认值
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        ConfigValue<?> v = values.get(key);
        if (v != null && v.get() instanceof Boolean b) {
            return b;
        }
        return defaultValue;
    }

    /**
     * @return 已定义配置键不可变视图
     */
    public java.util.Set<String> keys() {
        return java.util.Collections.unmodifiableSet(values.keySet());
    }
}
