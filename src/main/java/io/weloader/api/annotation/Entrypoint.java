package io.weloader.api.annotation;

import io.weloader.mod.LoadStage;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注模组入口方法，在指定生命周期阶段被加载器反射调用。
 *
 * <p>方法签名允许两种形态：{@code public void onXxx()} 或
 * {@code public void onXxx(ModContext ctx)}。</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Entrypoint {

    /**
     * @return 绑定的生命周期阶段，默认 {@link LoadStage#INIT}
     */
    LoadStage stage() default LoadStage.INIT;
}
