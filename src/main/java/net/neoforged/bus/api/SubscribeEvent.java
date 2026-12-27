package net.neoforged.bus.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 订阅方法标注。对应 NeoForge {@code net.neoforged.bus.api.SubscribeEvent}。
 *
 * <p>自研兼容实现：总线扫描标注本注解的单参方法并登记为监听。扫描规则（静态/实例、
 * 可见性、方法继承）以上游 EventBus 源码为准，部分规则待复核。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SubscribeEvent {
}
