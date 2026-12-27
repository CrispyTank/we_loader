package net.neoforged.fml.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * NeoForge 模组类标记注解。对应 FML {@code net.neoforged.fml.common.Mod}。
 *
 * <p>自研兼容注解：当前加载器以 {@code neoforge.mods.toml} 元数据为准，
 * 本注解仅作为真实 FML 类型的引用占位，不在扫描时强制解析其属性。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {

    /**
     * @return 模组 id
     */
    String modId() default "";

    /**
     * @return 显示名
     */
    String name() default "";

    /**
     * @return 版本
     */
    String version() default "";

    /**
     * @return 作者
     */
    String authors() default "";

    /**
     * @return 描述
     */
    String description() default "";
}
