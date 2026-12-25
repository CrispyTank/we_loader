package io.weloader.api.event;

import io.weloader.api.annotation.EventHandler;
import io.weloader.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 极简事件总线。
 *
 * <p>订阅：把对象实例上所有 {@link EventHandler} 方法登记进来；
 * 派发：按注册顺序依次调用订阅者；单个订阅者抛错被捕获记录，不影响其余订阅者。</p>
 */
public class EventBus {

    private static final class Subscriber {
        private final Object instance;
        private final Method method;

        private Subscriber(Object instance, Method method) {
            this.instance = instance;
            this.method = method;
        }
    }

    private final List<Subscriber> subscribers = new ArrayList<>();
    private final Map<Class<?>, Boolean> subscribed = new ConcurrentHashMap<>();

    /**
     * 扫描实例上的 {@link EventHandler} 方法并订阅。
     *
     * @param instance 模组对象实例
     */
    public void subscribe(Object instance) {
        if (instance == null) {
            return;
        }
        Method[] methods = instance.getClass().getDeclaredMethods();
        for (Method method : methods) {
            if (!method.isAnnotationPresent(EventHandler.class)) {
                continue;
            }
            if (method.getParameterCount() != 1
                    || !Event.class.isAssignableFrom(method.getParameterTypes()[0])) {
                Log.warn("事件订阅方法签名非法，已跳过: " + instance.getClass().getName() + "#" + method.getName());
                continue;
            }
            method.setAccessible(true);
            subscribers.add(new Subscriber(instance, method));
        }
    }

    /**
     * 发布事件，按注册顺序派发给所有匹配的订阅者。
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
