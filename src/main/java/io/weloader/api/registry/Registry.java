package io.weloader.api.registry;

import io.weloader.exception.DuplicateRegistrationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 极简注册表：按字符串 id 注册与查询对象。
 *
 * @param <T> 注册值类型
 */
public final class Registry<T> {

    private final Map<String, T> entries = new LinkedHashMap<>();

    /**
     * 注册一项。重复 id 抛出 {@link DuplicateRegistrationException}。
     *
     * @param id    注册 id
     * @param value 注册值
     */
    public void register(String id, T value) {
        if (id == null || id.isBlank()) {
            throw new DuplicateRegistrationException("注册 id 不能为空");
        }
        if (entries.containsKey(id)) {
            throw new DuplicateRegistrationException("注册表重复注册 id: " + id);
        }
        entries.put(id, value);
    }

    /**
     * 按 id 查询。
     *
     * @param id 注册 id
     * @return 注册值，不存在返回 null
     */
    public T get(String id) {
        return entries.get(id);
    }

    /**
     * 判断 id 是否已注册。
     *
     * @param id 注册 id
     * @return 已注册返回 true
     */
    public boolean contains(String id) {
        return entries.containsKey(id);
    }

    /**
     * @return 已注册 id 不可变集合
     */
    public Set<String> ids() {
        return Collections.unmodifiableSet(entries.keySet());
    }

    /**
     * @return 已注册值不可变列表
     */
    public List<T> values() {
        return Collections.unmodifiableList(new ArrayList<>(entries.values()));
    }
}
