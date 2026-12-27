package io.weloader.api.registry;

import io.weloader.exception.DuplicateRegistrationException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 内容描述符：模组要注册到游戏世界的内容（物品/方块/实体类型等）的自建描述模型。
 *
 * <p>当前仅在加载器内部 {@link ContentRegistry} 登记，尚未真正落到 MC 物品/方块/
 * 实体上（待世界挂接）；描述符不引用任何 MC 类型，保持加载器与游戏解耦。</p>
 */
public class ContentDescriptor {

    private final ContentCategory category;
    private final String id;
    private final String displayName;
    private final String description;
    private final Map<String, String> properties;

    /**
     * @param category    内容类别
     * @param id          命名空间 id（形如 {@code namespace:path}）
     * @param displayName 显示名
     * @param description 描述（可为空）
     */
    public ContentDescriptor(ContentCategory category, String id, String displayName, String description) {
        this.category = Objects.requireNonNull(category, "category");
        this.id = requireId(id);
        this.displayName = displayName == null ? "" : displayName;
        this.description = description == null ? "" : description;
        this.properties = new LinkedHashMap<>();
    }

    private static String requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new DuplicateRegistrationException("内容描述符 id 不能为空");
        }
        return id.trim();
    }

    /**
     * @return 内容类别
     */
    public ContentCategory getCategory() {
        return category;
    }

    /**
     * @return 命名空间 id
     */
    public String getId() {
        return id;
    }

    /**
     * @return 显示名
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return 描述（缺省为空串）
     */
    public String getDescription() {
        return description;
    }

    /**
     * 附加一个自定义属性。
     *
     * @param key   属性键
     * @param value 属性值
     * @return 描述符自身（链式）
     */
    public ContentDescriptor property(String key, String value) {
        if (key != null && !key.isBlank()) {
            properties.put(key, value == null ? "" : value);
        }
        return this;
    }

    /**
     * @return 自定义属性不可变视图
     */
    public Map<String, String> getProperties() {
        return Collections.unmodifiableMap(properties);
    }

    /**
     * 读取自定义属性。
     *
     * @param key 属性键
     * @return 属性值，不存在返回 null
     */
    public String getProperty(String key) {
        return properties.get(key);
    }
}
