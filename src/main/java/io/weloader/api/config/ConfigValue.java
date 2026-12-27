package io.weloader.api.config;

/**
 * 单个配置项：持有键、默认值与当前值。
 *
 * @param <T> 值类型
 */
public final class ConfigValue<T> {

    private final String key;
    private final T defaultValue;
    private T value;

    /**
     * @param key          配置键
     * @param defaultValue 默认值
     */
    public ConfigValue(String key, T defaultValue) {
        this.key = key;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    /**
     * @return 配置键
     */
    public String getKey() {
        return key;
    }

    /**
     * @return 默认值
     */
    public T getDefaultValue() {
        return defaultValue;
    }

    /**
     * @return 当前值；未设置时返回默认值
     */
    public T get() {
        return value;
    }

    /**
     * 设置当前值。
     *
     * @param value 新值
     */
    public void set(T value) {
        this.value = value;
    }
}
