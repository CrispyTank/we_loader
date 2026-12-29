package net.neoforged.fml.common;

import net.neoforged.api.distmarker.Dist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 事件订阅者标记注解。对应上游 {@code net.neoforged.fml.common.EventBusSubscriber}。
 *
 * <p>标注类会被扫描 {@link SubscribeEvent} 标注的静态方法；实现 {@code IModBusEvent} 的
 * 事件入模组私有总线，其余入全局总线。总线分派链路待真实 MC 链路复核。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EventBusSubscriber {

    /**
     * @return 订阅者生效的环境侧别；默认双侧
     */
    Dist[] value() default { Dist.CLIENT, Dist.DEDICATED_SERVER };

    /**
     * @return 关联模组 id；空串表示不关联
     */
    String modid() default "";
}
