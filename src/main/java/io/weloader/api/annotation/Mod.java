package io.weloader.api.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注一个 WE Loader 原生模组主类。
 *
 * <p>保留策略为 RUNTIME，加载器在类加载后读取注解元数据。
 * 字段可被 {@code we.mod.json} 覆盖；元数据文件缺省时注解即可独立描述模组。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {

    /**
     * @return 模组唯一 id（小写字母数字短横线）
     */
    String id();

    /**
     * @return 模组显示名
     */
    String name() default "";

    /**
     * @return 模组版本号
     */
    String version() default "1.0.0";

    /**
     * @return 作者
     */
    String authors() default "";
}
