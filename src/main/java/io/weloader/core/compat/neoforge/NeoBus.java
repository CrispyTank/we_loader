package io.weloader.core.compat.neoforge;

import io.weloader.core.compat.ReflectionMapping;
import io.weloader.util.Log;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * 单模组 FML 事件总线实现。
 *
 * <p>派发规则：监听按事件类型登记，匹配时遍历已登记类型，支持子类/超类型匹配；
 * 同类型内按优先级数值降序稳定排序；单订阅者异常被隔离，不中断其余监听。
 * 取消标志只用于内部派发（是否把已取消事件分发给对应监听），{@link #post} 返回事件本身。
 * 可取消事件兼容门面 {@link ICancellableEvent} 与核心 {@link CancelableEvent} 两套标记。</p>
 */
public final class NeoBus implements IEventBus {

    private static final class Entry {
        private final Class<?> eventType;
        private final int rank;
        private final boolean receiveCanceled;
        private final Consumer<Object> consumer;
        private final Object owner;
        private final int index;

        private Entry(Class<?> eventType, int rank, boolean receiveCanceled,
                      Consumer<Object> consumer, Object owner, int index) {
            this.eventType = eventType;
            this.rank = rank;
            this.receiveCanceled = receiveCanceled;
            this.consumer = consumer;
            this.owner = owner;
            this.index = index;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private boolean started = true;
    private int sequence = 0;

    // ---- Consumer 监听登记 ----

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addListener(null, EventPriority.NORMAL, false, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(Class<T> eventType, Consumer<T> consumer) {
        addListener(eventType, EventPriority.NORMAL, false, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addListener(null, priority, false, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Class<T> eventType, Consumer<T> consumer) {
        addListener(eventType, priority, false, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer) {
        addListener(null, priority, receiveCanceled, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled,
                                               Class<T> eventType, Consumer<T> consumer) {
        addListener(eventType, priority, receiveCanceled, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCanceled, Consumer<T> consumer) {
        addListener(null, EventPriority.NORMAL, receiveCanceled, consumer, consumer);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer) {
        addListener(eventType, EventPriority.NORMAL, receiveCanceled, consumer, consumer);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private <T extends Event> void addListener(Class<T> eventType, EventPriority priority,
                                               boolean receiveCanceled, Consumer<T> consumer, Object owner) {
        if (consumer == null) {
            return;
        }
        EventPriority p = priority == null ? EventPriority.NORMAL : priority;
        entries.add(new Entry(eventType, p.rank(), receiveCanceled,
                (Consumer<Object>) (Consumer) consumer, owner, sequence++));
    }

    // ---- 注解方法扫描登记 ----

    @Override
    public void register(Object target) {
        if (target == null) {
            return;
        }
        if (target instanceof Class<?> type) {
            scanMethods(type, null, true);
        } else if (target instanceof Method method) {
            registerMethod(method, null);
        } else {
            scanMethods(target.getClass(), target, false);
        }
    }

    private void scanMethods(Class<?> type, Object instance, boolean requireStatic) {
        // 枚举 / 逐条解析形参类型时的链接期失败按隔离语义跳过，不中断整个总线扫描。
        Method[] methods = ReflectionMapping.safeMethods(type);
        for (Method method : methods) {
            try {
                if (!method.isAnnotationPresent(SubscribeEvent.class)) {
                    continue;
                }
                if (Modifier.isStatic(method.getModifiers()) != requireStatic) {
                    continue;
                }
                registerMethod(method, instance);
            } catch (LinkageError | RuntimeException t) {
                Log.warn("NeoForge 监听方法反射类型解析失败，已跳过: " + type.getName() + "#" + method.getName()
                        + "，原因: " + t.getMessage());
            }
        }
    }

    private void registerMethod(Method method, Object instance) {
        Class<?> eventType;
        try {
            if (method.getParameterCount() != 1) {
                return;
            }
            eventType = method.getParameterTypes()[0];
        } catch (LinkageError | RuntimeException t) {
            Log.warn("NeoForge 监听方法事件类型解析失败，已跳过: " + method.getName()
                    + "，原因: " + t.getMessage());
            return;
        }
        if (!Event.class.isAssignableFrom(eventType)) {
            return;
        }
        SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
        EventPriority priority = annotation == null ? EventPriority.NORMAL : annotation.priority();
        boolean receiveCanceled = annotation != null && annotation.receiveCanceled();
        method.setAccessible(true);
        Consumer<Object> consumer = event -> {
            try {
                method.invoke(instance, event);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("订阅方法调用失败: " + method.getName(), ex);
            }
        };
        entries.add(new Entry(eventType, priority.rank(), receiveCanceled, consumer,
                instance != null ? instance : method, sequence++));
    }

    @Override
    public void unregister(Object object) {
        if (object == null) {
            return;
        }
        entries.removeIf(entry -> entry.owner == object);
    }

    // ---- 派发 ----

    @Override
    public <T extends Event> T post(T event) {
        if (event == null) {
            return null;
        }
        dispatch(entries, event);
        return event;
    }

    @Override
    public <T extends Event> T post(EventPriority phase, T event) {
        if (event == null || phase == null) {
            return event;
        }
        List<Entry> phaseEntries = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.rank == phase.rank()) {
                phaseEntries.add(entry);
            }
        }
        dispatch(phaseEntries, event);
        return event;
    }

    private void dispatch(List<Entry> matched, Event event) {
        List<Entry> sorted = new ArrayList<>(matched);
        // 优先级降序，稳定排序（同优先级保持登记顺序）
        sorted.sort(Comparator.comparingInt((Entry e) -> e.rank).reversed()
                .thenComparingInt(e -> e.index));
        boolean canceled = isCanceled(event);
        for (Entry entry : sorted) {
            if (entry.eventType != null && !entry.eventType.isInstance(event)) {
                continue;
            }
            if (canceled && !entry.receiveCanceled) {
                continue;
            }
            try {
                entry.consumer.accept(event);
            } catch (Throwable t) {
                Log.error("NeoForge 总线监听执行失败，已隔离: " + t.getMessage());
            }
        }
    }

    private static boolean isCanceled(Event event) {
        if (event instanceof ICancellableEvent cancellable) {
            return cancellable.isCanceled();
        }
        return false;
    }

    @Override
    public void start() {
        started = true;
    }

    /**
     * @return 当前总线注册的监听数（探针用）
     */
    public int listenerCount() {
        return entries.size();
    }

    /**
     * @return 总线是否已启动（探针用）
     */
    public boolean isStarted() {
        return started;
    }
}
