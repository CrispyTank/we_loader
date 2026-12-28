package net.fabricmc.fabric.api.event;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * B2 兼容门面，对应上游 {@code net.fabricmc.fabric.api.event.AutoInvokingEvent}。
 *
 * <p>标注该 {@link Event} 为「自动调用」事件：当上下文参数类型实现了回调接口时，
 * 事件无需手动注册即可被自动调用。注解仅为声明性元数据，事件工厂需自行检查参数类型
 * 并完成调用。</p>
 *
 * <p>BLOCKED-on-real-MC：真实自动调用判定与派发链路绑定 MC 上下文，无头环境未验证；
 * 本注解保留上游保留期（RUNTIME）与挂载目标（字段 / 方法），方法体无自研逻辑。</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.FIELD, ElementType.METHOD })
public @interface AutoInvokingEvent {
}
