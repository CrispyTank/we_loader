package net.fabricmc.fabric.api.event;

import net.fabricmc.fabric.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Fabric 事件构造器门面。对应上游 {@code net.fabricmc.fabric.api.event.EventFactory}。
 *
 * <p>自研兼容实现：数组式监听注册表，监听集合通过提供的 {@link Function} 聚合为 invoker。
 * 真实事件派发链路绑定 MC 生命周期/世界/客户端回调，BLOCKED-on-real-MC（无头环境未验证）。</p>
 */
public final class EventFactory {
    private EventFactory() {
    }

    /**
     * 创建数组式 Event。
     *
     * @param type           监听类类型
     * @param invokerFactory 聚合函数：监听数组 → invoker
     * @param <T>            监听类型
     * @return Event 实例
     */
    public static <T> Event<T> createArrayBacked(Class<? super T> type, Function<T[], T> invokerFactory) {
        return new ArrayBackedEvent<>(type, null, invokerFactory);
    }

    /**
     * 创建带空 invoker 的数组式 Event。
     *
     * @param type           监听类类型
     * @param emptyInvoker   无监听时使用的空 invoker
     * @param invokerFactory 聚合函数
     * @param <T>            监听类型
     * @return Event 实例
     */
    public static <T> Event<T> createArrayBacked(Class<T> type, T emptyInvoker, Function<T[], T> invokerFactory) {
        return new ArrayBackedEvent<>(type, emptyInvoker, invokerFactory);
    }

    /**
     * 带默认阶段的数组式 Event（阶段排序为待复核占位）。
     *
     * @param type           监听类类型
     * @param invokerFactory 聚合函数
     * @param defaultPhases  默认阶段（必须包含 {@link Event#DEFAULT_PHASE}）
     * @param <T>            监听类型
     * @return Event 实例
     */
    public static <T> Event<T> createWithPhases(Class<? super T> type, Function<T[], T> invokerFactory,
                                               Identifier... defaultPhases) {
        return createArrayBacked(type, invokerFactory);
    }

    /**
     * @param handler 监听实例
     * @return 监听类名（deprecated，保留签名位）
     * @deprecated 上游已弃用
     */
    @Deprecated
    public static String getHandlerName(Object handler) {
        return handler == null ? "null" : handler.getClass().getName();
    }

    /**
     * @return 恒 false（deprecated，保留签名位）
     * @deprecated 上游已弃用
     */
    @Deprecated
    public static boolean isProfilingEnabled() {
        return false;
    }

    /**
     * 失效并重建 invoker（deprecated，保留签名位，本层为无操作）。
     *
     * @deprecated 上游已弃用
     */
    @Deprecated(forRemoval = true)
    public static void invalidate() {
    }

    /**
     * 数组式 Event 自研实现。
     *
     * @param <T> 监听类型
     */
    private static final class ArrayBackedEvent<T> extends Event<T> {
        private final Class<? super T> type;
        private final T emptyInvoker;
        private final Function<T[], T> invokerFactory;
        private final List<T> listeners = new ArrayList<>();

        ArrayBackedEvent(Class<? super T> type, T emptyInvoker, Function<T[], T> invokerFactory) {
            this.type = type;
            this.emptyInvoker = emptyInvoker;
            this.invokerFactory = invokerFactory;
            rebuild();
        }

        @Override
        public void register(T listener) {
            if (listener == null) {
                return;
            }
            listeners.add(listener);
            rebuild();
        }

        @SuppressWarnings("unchecked")
        private void rebuild() {
            if (listeners.isEmpty()) {
                invoker = emptyInvoker;
            } else if (listeners.size() == 1) {
                invoker = listeners.get(0);
            } else if (invokerFactory != null) {
                T[] array = (T[]) java.lang.reflect.Array.newInstance(type, listeners.size());
                listeners.toArray(array);
                invoker = invokerFactory.apply(array);
            }
        }
    }
}
