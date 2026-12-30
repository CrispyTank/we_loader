package io.weloader.core.compat.mixin;

import weave.intercept.HookKind;
import weave.registration.MixinPhase;

/**
 * 一条已登记绑定的只读快照，供测试断言与排障检索。
 *
 * @param id              稳定注册身份
 * @param targetInternalName 目标类型 JVM 内部名
 * @param methodName      目标方法名
 * @param descriptor      目标方法描述符
 * @param at              注入点位置
 * @param phase           相对目标行为的阶段
 * @param hookKind        派生的 weave 钩子类型
 * @since 17
 */
public record BindingSnapshot(String id,
                              String targetInternalName,
                              String methodName,
                              String descriptor,
                              InjectPoint at,
                              MixinPhase phase,
                              HookKind hookKind) {
}
