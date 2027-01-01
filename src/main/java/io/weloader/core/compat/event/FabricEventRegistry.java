package io.weloader.core.compat.event;

import net.fabricmc.fabric.api.event.Event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fabric 事件句柄中央注册表（beta.9）。
 *
 * <p>背景：Fabric 门面各生命周期/网络/渲染类上的静态 {@code Event<T>} 句柄此前为 {@code null}，
 * 模组在 {@code ServerLifecycleEvents.SERVER_STARTED.register(...)} 这类静态句柄上直接解引用即抛 NPE。
 * 本注册表为每个句柄构造一个真实可 {@code register} 的 {@link Event} 实例，监听器按事件键登记到
 * 内部总线；派发（fire / 回调求值）仍绑定真实 MC 生命周期/世界/客户端回调，属 BLOCKED-on-real-MC，
 * 无头环境只验证注册位与回调清单取回，不触发真实回调。</p>
 *
 * <p>invoker 语义：无监听时为 {@code null}；单监听时 invoker 透传该监听；多监听的聚合 invoker
 * 依赖真实 MC 回调派发语义，本轮保留为 {@code null}，监听器仍完整保留在表内可取回。</p>
 */
public final class FabricEventRegistry {

    private static final Map<String, List<Object>> LISTENERS = new ConcurrentHashMap<>();

    private FabricEventRegistry() {
    }

    /**
     * 为一个事件键构造真实可注册的 {@link Event<Object>} 句柄。
     *
     * @param key 事件稳定键（通常为 {@code 类简单名.字段名}）
     * @return 可 register 的事件实例
     */
    public static Event<Object> create(String key) {
        return new RegistryEvent(key);
    }

    /**
     * 取回某事件键已登记的监听器（不可变视图）。
     *
     * @param key 事件稳定键
     * @return 已登记监听器列表；无登记时返回空列表
     */
    public static List<Object> listeners(String key) {
        List<Object> list = LISTENERS.get(key);
        return list == null ? List.of() : List.copyOf(list);
    }

    /** 清空全部已登记监听器（测试隔离 / 卸载用）。 */
    public static void clear() {
        LISTENERS.clear();
    }

    /** 中央表驱动的 Event 实现：register 写入中央表并按既有透传语义重建 invoker。 */
    private static final class RegistryEvent extends Event<Object> {
        private final String key;

        private RegistryEvent(String key) {
            this.key = key;
        }

        @Override
        public void register(Object listener) {
            if (listener == null) {
                return;
            }
            LISTENERS.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(listener);
            rebuild();
        }

        /** 无监听 → invoker null；单监听 → invoker 透传；多监听聚合 invoker BLOCKED-on-real-MC。 */
        private void rebuild() {
            List<Object> list = LISTENERS.get(key);
            if (list == null || list.isEmpty()) {
                invoker = null;
            } else if (list.size() == 1) {
                invoker = list.get(0);
            }
            // 多监听：聚合 invoker 依赖真实 MC 派发语义，本轮不构造；监听保留在表内。
        }
    }
}
