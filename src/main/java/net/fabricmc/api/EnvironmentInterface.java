package net.fabricmc.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 单条环境-接口标注。对应 Fabric Loader API
 * {@code net.fabricmc.api.EnvironmentInterface}。
 *
 * <p>配合 {@link EnvironmentInterfaces} 使用；自研兼容层仅保留注解与读取位。</p>
 */
@Repeatable(EnvironmentInterfaces.class)
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface EnvironmentInterface {

    /**
     * @return 适用环境侧别
     */
    EnvType value();

    /**
     * @return 被限定接口类型
     */
    Class<?> itf();
}
