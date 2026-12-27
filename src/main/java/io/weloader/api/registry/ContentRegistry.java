package io.weloader.api.registry;

import io.weloader.exception.DuplicateRegistrationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模组内容注册表：按类别 + id 登记 {@link ContentDescriptor}。
 *
 * <p>每个模组持有私有实例（经 {@code ModContext.getContentRegistry()} 获取）。
 * 当前仅登记自建描述模型，未落地 MC 世界（待世界挂接）。同一类别内重复 id 注册
 * 抛出 {@link DuplicateRegistrationException}。</p>
 */
public final class ContentRegistry {

    private final Map<String, ContentDescriptor> entries = new LinkedHashMap<>();

    private static String key(ContentCategory category, String id) {
        return category.name() + "::" + id;
    }

    /**
     * 登记一个内容描述符。
     *
     * @param descriptor 描述符
     * @throws DuplicateRegistrationException 同类别内 id 重复
     */
    public void register(ContentDescriptor descriptor) {
        if (descriptor == null) {
            throw new DuplicateRegistrationException("内容描述符不能为空");
        }
        String key = key(descriptor.getCategory(), descriptor.getId());
        if (entries.containsKey(key)) {
            throw new DuplicateRegistrationException("内容注册表重复注册: " + key);
        }
        entries.put(key, descriptor);
    }

    /**
     * 按类别与 id 查询。
     *
     * @param category 类别
     * @param id       命名空间 id
     * @return 描述符，不存在返回 null
     */
    public ContentDescriptor get(ContentCategory category, String id) {
        if (category == null || id == null) {
            return null;
        }
        return entries.get(key(category, id));
    }

    /**
     * 列出指定类别的全部描述符（注册顺序）。
     *
     * @param category 类别
     * @return 不可变列表
     */
    public List<ContentDescriptor> list(ContentCategory category) {
        List<ContentDescriptor> result = new ArrayList<>();
        for (ContentDescriptor descriptor : entries.values()) {
            if (descriptor.getCategory() == category) {
                result.add(descriptor);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * @return 全部已登记描述符（注册顺序，不可变）
     */
    public List<ContentDescriptor> all() {
        return Collections.unmodifiableList(new ArrayList<>(entries.values()));
    }

    /**
     * @param category 类别
     * @param id       命名空间 id
     * @return 是否已登记
     */
    public boolean contains(ContentCategory category, String id) {
        return category != null && id != null && entries.containsKey(key(category, id));
    }
}
