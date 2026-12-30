package io.weloader.core.compat.mixin;

/**
 * 解析器入参：一条 {@code @Inject} 声明的原始描述串（尚未归一化）。
 *
 * <p>与 {@link InjectSpec} 的区别：本类型保留字符串形态，交由 {@link MixinSpecParser}
 * 做校验与归一化；{@code phase} 可为空，空值时按注入点派生默认阶段。</p>
 *
 * @param methodName 目标方法名
 * @param descriptor 目标方法 JVM 描述符
 * @param at         注入点描述串（HEAD / RETURN）
 * @param phase      显式阶段描述串（BEFORE_TARGET / AFTER_TARGET），可为空
 * @since 17
 */
public record InjectSpecInput(String methodName,
                              String descriptor,
                              String at,
                              String phase) {
}
