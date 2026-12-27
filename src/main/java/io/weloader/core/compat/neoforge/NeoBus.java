package io.weloader.core.compat.neoforge;

import io.weloader.api.event.CancelableEvent;
import io.weloader.util.Log;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IFilter;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 单模组 FML 事件总线实现。
 *
 * <p>派发规则：监听按事件类型登记，匹配时遍历已登记类型，支持子类/超类型匹配；
 * 同类型内按优先级数值降序稳定排序；单订阅者异常被隔离，不中断其余监听。
 * 可取消事件支持 WE 核心 {@link CancelableEvent} 与门面 {@link ICancellableEvent} 两套标记。</p>
 */
public final class NeoBus implements IEventBus {

    private static final class Entry {
        private final Class<?> type;
        private final int priority;
        private final IEventListener<Object> listener;

        private Entry(Class<?> type, int priority, IEventListener<Object> listener) {
            this.type = type;
            this.priority = priority;
            this.listener = listener;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    @Override
    public <T> void addListener(Class<T> type, IEventListener<T> listener) {
        addListener(type, EventPriority.NORMAL, listener);
    }

    @Override
    public <T> void addListener(Class<T> type, EventPriority priority, IEventListener<T> listener) {
        if (type == null || listener == null) {
            return;
        }
        EventPriority p = priority == null ? EventPriority.NORMAL : priority;
        entries.add(new Entry(type, p.rank(), (IEventListener<Object>) listener));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> void addListener(Class<T> type, EventPriority priority, IEventListener<T> listener,
                                IFilter<T>... filters) {
        // 过滤器数组为待复核占位：当前不参与过滤判定
        addListener(type, priority, listener);
    }

    @Override
    public void addListener(Object subscriber) {
        if (subscriber == null) {
            return;
        }
        for (Method method : subscriber.getClass().getDeclaredMethods()) {
            if (!method.isAnnotationPresent(SubscribeEvent.class)) {
                continue;
            }
            if (method.getParameterCount() != 1) {
                continue;
            }
            Class<?> eventType = method.getParameterTypes()[0];
            method.setAccessible(true);
            entries.add(new Entry(eventType, EventPriority.NORMAL.rank(), e -> {
                try {
                    method.invoke(subscriber, e);
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalStateException("订阅方法调用失败: " + method.getName(), ex);
                }
            }));
        }
    }

    @Override
    public boolean post(Object event) {
        if (event == null) {
            return true;
        }
        List<Entry> matched = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.type.isInstance(event)) {
                matched.add(entry);
            }
        }
        // 优先级降序，稳定排序（同优先级保持登记顺序）
        matched.sort(Comparator.comparingInt((Entry e) -> e.priority).reversed());
        for (Entry entry : matched) {
            try {
                entry.listener.invoke(event);
            } catch (Throwable t) {
                Log.error("NeoForge 总线监听执行失败，已隔离: " + t.getMessage());
            }
        }
        if (event instanceof CancelableEvent cancelable) {
            return !cancelable.isCanceled();
        }
        if (event instanceof ICancellableEvent cancellable) {
            return !cancellable.isCanceled();
        }
        return true;
    }

    /**
     * @return 当前总线注册的监听数（探针用）
     */
    public int listenerCount() {
        return entries.size();
    }
}
