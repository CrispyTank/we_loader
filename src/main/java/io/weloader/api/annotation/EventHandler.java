package io.weloader.api.annotation;

import io.weloader.api.event.EventPriority;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注事件订阅方法。方法签名必须为
 * {@code public void onXxx(EventType event)}，事件类型决定订阅的事件总线通道。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface EventHandler {

    /**
     * @return 订阅优先级，默认 {@link EventPriority#NORMAL}；数值越大越先派发
     */
    int priority() default EventPriority.NORMAL;
}
