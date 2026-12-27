package net.fabricmc.loader.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * 跨模组共享对象表。对应 Fabric Loader API {@code net.fabricmc.loader.api.ObjectShare}。
 *
 * <p>自研兼容实现：线程安全键值表；key 建议以 {@code modid:xxx} 前缀避免冲突。
 * {@link #whenAvailable} 登记的回调在值已存在时立即同步执行，否则待后续 put 触发。</p>
 */
public final class ObjectShare {

    private final Map<String, Object> values = new ConcurrentHashMap<>();
    private final Map<String, BiConsumer<String, Object>> pending = new ConcurrentHashMap<>();

    /**
     * 取共享对象。
     *
     * @param key 键
     * @return 共享对象，缺失返回 null
     */
    public Object get(String key) {
        return key == null ? null : values.get(key);
    }

    /**
     * 登记值可用回调；值已存在时立即执行，否则在 {@link #put} 时触发一次。
     *
     * @param key      键
     * @param consumer 回调（key, value）
     */
    public void whenAvailable(String key, BiConsumer<String, Object> consumer) {
        if (key == null || consumer == null) {
            return;
        }
        Object existing = values.get(key);
        if (existing != null) {
            consumer.accept(key, existing);
            return;
        }
        pending.put(key, consumer);
    }

    /**
     * 存入共享对象并触发等待回调。
     *
     * @param key   键
     * @param value 对象
     * @return 此前的值，无则返回 null
     */
    public Object put(String key, Object value) {
        if (key == null) {
            return null;
        }
        Object previous = values.put(key, value);
        BiConsumer<String, Object> consumer = pending.remove(key);
        if (consumer != null) {
            consumer.accept(key, value);
        }
        return previous;
    }

    /**
     * 仅在键缺失时存入。
     *
     * @param key   键
     * @param value 对象
     * @return 既有值；缺失返回 null
     */
    public Object putIfAbsent(String key, Object value) {
        if (key == null) {
            return null;
        }
        Object previous = values.putIfAbsent(key, value);
        if (previous == null) {
            BiConsumer<String, Object> consumer = pending.remove(key);
            if (consumer != null) {
                consumer.accept(key, value);
            }
        }
        return previous;
    }

    /**
     * 移除共享对象。
     *
     * @param key 键
     * @return 被移除的值，无则返回 null
     */
    public Object remove(String key) {
        if (key == null) {
            return null;
        }
        pending.remove(key);
        return values.remove(key);
    }

    /**
     * 清空全部共享对象与等待回调（测试隔离/关闭钩子用）。
     */
    public void clear() {
        values.clear();
        pending.clear();
    }
}
