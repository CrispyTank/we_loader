package net.fabricmc.loader.api.metadata;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 模组联系方式信息。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.ContactInformation}。
 *
 * <p>自研兼容实现：内部持有不可变键值表；未知键返回空 {@link Optional}。</p>
 */
public final class ContactInformation {

    /** 主页键。 */
    public static final String HOMEPAGE = "homepage";
    /** 问题跟踪键。 */
    public static final String ISSUES = "issues";
    /** 源码仓库键。 */
    public static final String SOURCES = "sources";
    /** IRC 频道键。 */
    public static final String IRC = "irc";

    /** 空联系方式。 */
    public static final ContactInformation EMPTY = new ContactInformation(Collections.emptyMap());

    private final Map<String, String> values;

    /**
     * @param values 联系方式键值表（空值归一为空表）
     */
    public ContactInformation(Map<String, String> values) {
        this.values = values == null || values.isEmpty()
                ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /**
     * 按键查询联系方式。
     *
     * @param key 联系键（{@link #HOMEPAGE} 等）
     * @return 对应值，缺失返回空
     */
    public Optional<String> get(String key) {
        if (key == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(values.get(key));
    }

    /**
     * @return 不可变联系方式键值表
     */
    public Map<String, String> asMap() {
        return values;
    }

    @Override
    public String toString() {
        return "ContactInformation" + values;
    }
}
