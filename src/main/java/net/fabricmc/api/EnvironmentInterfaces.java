package net.fabricmc.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 环境限定接口标注集合。对应 Fabric Loader API
 * {@code net.fabricmc.api.EnvironmentInterfaces}。
 *
 * <p>标注实现接口的环境限定；自研兼容层仅保留注解与读取位，真实裁剪为 B2。</p>
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface EnvironmentInterfaces {

    /**
     * @return 环境-接口标注条目
     */
    EnvironmentInterface[] value();
}
