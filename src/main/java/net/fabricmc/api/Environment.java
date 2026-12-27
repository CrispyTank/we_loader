package net.fabricmc.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 环境限定标注。对应 Fabric Loader API {@code net.fabricmc.api.Environment}。
 *
 * <p>标注类/成员仅在指定环境加载；自研兼容层当前仅保留注解与值读取位，
 * 真实的按环境裁剪类加载属于 B2（待真实 MC 运行时验证）。</p>
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD,
        ElementType.CONSTRUCTOR, ElementType.PACKAGE})
public @interface Environment {

    /**
     * @return 适用环境侧别
     */
    EnvType value();
}
