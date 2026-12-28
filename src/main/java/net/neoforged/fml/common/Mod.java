package net.neoforged.fml.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * NeoForge 模组类标记注解。对应 FML {@code net.neoforged.fml.common.Mod}。
 *
 * <p>依据 21.10 用法与证据清单：单值 {@link #value()} 即模组 id；注解其余成员
 * （显示名、版本、作者、依赖等）未在二进制取得复核，门面不编造，待真实链路落地。
 * 当前加载器以 {@code neoforge.mods.toml} 元数据为准，本注解仅作类型引用占位。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {

    /**
     * @return 模组 id
     */
    String value();
}
