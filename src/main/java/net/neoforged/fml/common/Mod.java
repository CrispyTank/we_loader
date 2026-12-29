package net.neoforged.fml.common;

import net.neoforged.api.distmarker.Dist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * NeoForge 模组类标记注解。对应上游 {@code net.neoforged.fml.common.Mod}。
 *
 * <p>自研兼容实现：注解成员按 fml-main 源码对齐；当前加载器以
 * {@code neoforge.mods.toml} 元数据为准，本注解用于类型引用与元数据读取。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {

    /**
     * @return 模组 id
     */
    String value();

    /**
     * @return 模组可用的环境侧别；默认双侧
     */
    Dist[] dist() default { Dist.CLIENT, Dist.DEDICATED_SERVER };

    /**
     * @return 依赖模组 id 列表
     */
    String[] depends() default {};
}
