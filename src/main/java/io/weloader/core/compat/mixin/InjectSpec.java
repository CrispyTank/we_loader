package io.weloader.core.compat.mixin;

import weave.intercept.HookKind;
import weave.registration.MixinPhase;

/**
 * 单条注入规格：一条 {@code @Inject} 声明在本子集内的声明式描述。
 *
 * @param methodName  目标方法名（内部名，非描述符形式）
 * @param descriptor  目标方法 JVM 描述符（如 {@code ()Ljava/lang/String;}）
 * @param at          注入点位置（HEAD / RETURN）
 * @param phase       相对目标自身行为的阶段（HEAD 默认 BEFORE_TARGET，RETURN 默认 AFTER_TARGET）
 * @since 17
 */
public record InjectSpec(String methodName,
                         String descriptor,
                         InjectPoint at,
                         MixinPhase phase) {

    /**
     * 派生对应的 weave 钩子类型。
     *
     * @return HEAD → {@link HookKind#HEAD}；RETURN → {@link HookKind#RETURN_MODIFY}
     */
    public HookKind hookKind() {
        return at == InjectPoint.HEAD ? HookKind.HEAD : HookKind.RETURN_MODIFY;
    }
}
