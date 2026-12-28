package net.neoforged.bus.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 订阅方法标注。对应上游 {@code net.neoforged.bus.api.SubscribeEvent}（bus 8.0.5）。
 *
 * <p>自研兼容实现：总线扫描标注本注解的单参方法（形参为 {@link Event} 子类）并登记为监听。
 * 实例对象扫非 static 方法、Class 扫 static 方法、Method 扫 static；{@code receiveCanceled}
 * 控制是否继续收到已取消事件。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SubscribeEvent {

    /**
     * @return 监听优先级，默认 {@link EventPriority#NORMAL}
     */
    EventPriority priority() default EventPriority.NORMAL;

    /**
     * @return 是否接收已被取消的事件，默认 {@code false}
     */
    boolean receiveCanceled() default false;
}
