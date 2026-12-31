package net.neoforged.fml.common;

import net.neoforged.api.distmarker.Dist;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * NeoForge 模组类标记注解。对应上游 1.20.1 {@code net.minecraftforge.fml.common.Mod}。
 *
 * <p>自研兼容实现：1.20.1 上游 {@code @Mod} 仅声明 {@link #value()}。下列
 * {@link #dist()}/{@link #depends()} 在 1.20.1 上游不存在，属兼容占位并标注待复核，
 * 当前加载器以 {@code neoforge.mods.toml} 元数据为准，本注解用于类型引用与元数据读取。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {

    /**
     * @return 模组 id
     */
    String value();

    /**
     * 待复核：1.20.1 上游无此成员。
     *
     * @return 模组可用的环境侧别；默认双侧（占位）
     */
    Dist[] dist() default { Dist.CLIENT, Dist.DEDICATED_SERVER };

    /**
     * 待复核：1.20.1 上游无此成员。
     *
     * @return 依赖模组 id 列表（占位）
     */
    String[] depends() default {};
}
