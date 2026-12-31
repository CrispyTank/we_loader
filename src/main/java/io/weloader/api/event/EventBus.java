package io.weloader.api.event;

import io.weloader.api.annotation.EventHandler;
import io.weloader.core.compat.ReflectionMapping;
import io.weloader.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 事件总线。
 *
 * <p>订阅：把对象实例上所有 {@link EventHandler} 方法登记进来；
 * 派发：按优先级从高到低调用订阅者，同优先级保持注册顺序；单个订阅者抛错被捕获
 * 记录，不影响其余订阅者（异常隔离语义不变）。</p>
 */
public class EventBus {

    private static final class Subscriber {
        private final Object instance;
        private final Method method;
        private final int priority;
        private final int index;

        private Subscriber(Object instance, Method method, int priority, int index) {
            this.instance = instance;
            this.method = method;
            this.priority = EventPriority.clamp(priority);
            this.index = index;
        }
    }

    private final List<Subscriber> subscribers = new ArrayList<>();
    private final Map<Class<?>, Boolean> subscribed = new ConcurrentHashMap<>();
    private int sequence = 0;

    /**
     * 扫描实例上的 {@link EventHandler} 方法并订阅，优先级取注解 {@code priority}。
     *
     * @param instance 模组对象实例
     */
    public void subscribe(Object instance) {
        if (instance == null) {
            return;
        }
        Class<?> owner = instance.getClass();
        // 反射枚举方法时 JVM 会 eagerly 解析形参 / 返回类型；intermediary 类型链接失败
        // 按既有隔离语义跳过，不中断整个模组总线扫描（取证：r4 mezz_config 卡在
        // getDeclaredMethods 解析 intermediary 形参类型抛 NoClassDefFoundError）。
        Method[] methods = ReflectionMapping.safeMethods(owner);
        for (Method method : methods) {
            try {
                if (!method.isAnnotationPresent(EventHandler.class)) {
                    continue;
                }
                Class<?>[] paramTypes = method.getParameterTypes();
                if (paramTypes.length != 1 || !Event.class.isAssignableFrom(paramTypes[0])) {
                    Log.warn("事件订阅方法签名非法，已跳过: " + owner.getName() + "#" + method.getName());
                    continue;
                }
                method.setAccessible(true);
                int priority = method.getAnnotation(EventHandler.class).priority();
                synchronized (subscribers) {
                    subscribers.add(new Subscriber(instance, method, priority, sequence++));
                }
            } catch (LinkageError | RuntimeException t) {
                // 单条方法反射类型解析失败：跳过该方法，继续扫描其余订阅方法。
                Log.warn("事件方法反射类型解析失败，已跳过: " + owner.getName() + "#" + method.getName()
                        + "，原因: " + t.getMessage());
            }
        }
    }

    /**
     * 发布事件，按优先级（高→低）派发给类型匹配的订阅者；同优先级保持注册顺序。
     *
     * @param event 事件对象
     */
    public void post(Event event) {
        if (event == null) {
            return;
        }
        List<Subscriber> snapshot;
        synchronized (subscribers) {
            snapshot = new ArrayList<>(subscribers);
        }
        snapshot.sort(Comparator.comparingInt((Subscriber s) -> s.priority).reversed()
                .thenComparingInt(s -> s.index));
        for (Subscriber subscriber : snapshot) {
            Class<?> paramType = subscriber.method.getParameterTypes()[0];
            if (!paramType.isInstance(event)) {
                continue;
            }
            try {
                subscriber.method.invoke(subscriber.instance, event);
            } catch (Throwable t) {
                Log.error("事件订阅者执行失败，已隔离: "
                        + subscriber.instance.getClass().getName() + "#" + subscriber.method.getName()
                        + "，原因: " + t.getMessage());
            }
        }
    }

    /**
     * @return 当前订阅者数量（测试探针用）
     */
    public int subscriberCount() {
        synchronized (subscribers) {
            return subscribers.size();
        }
    }
}
