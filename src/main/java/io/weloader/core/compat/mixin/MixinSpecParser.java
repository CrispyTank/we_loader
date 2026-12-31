package io.weloader.core.compat.mixin;

import io.weloader.core.compat.ReflectionMapping;
import io.weloader.exception.ModParseException;
import weave.registration.MixinPhase;

import java.util.ArrayList;
import java.util.List;

/**
 * 最小 Mixin 规格解析器。
 *
 * <p>本子集不读取真实 {@code .class} 上的注解属性，也不解析 ASM 注解树；
 * 解析器接收手写描述串/列表，把 {@code @Mixin(targets="net/minecraft/class_xxx")} 与
 * {@code @Inject(method="m", at=@At("HEAD"), descriptor="()V")} 这类声明映射为
 * {@link MixinSpec} / {@link InjectSpec}。</p>
 *
 * <p>映射规则：</p>
 * <ul>
 *   <li>注入点 {@code HEAD} → {@link InjectPoint#HEAD} → {@code HookKind.HEAD}；</li>
 *   <li>注入点 {@code RETURN} → {@link InjectPoint#RETURN} → {@code HookKind.RETURN_MODIFY}；</li>
 *   <li>阶段缺省时：HEAD 派生 {@link MixinPhase#BEFORE_TARGET}，RETURN 派生
 *       {@link MixinPhase#AFTER_TARGET}。</li>
 * </ul>
 *
 * <p>解析非法（目标为空、方法名/描述符为空、注入点未知、阶段名未知）一律抛
 * {@link ModParseException}，不做静默兜底。</p>
 */
public final class MixinSpecParser {

    /** 工具类不可实例化。 */
    private MixinSpecParser() {
    }

    /**
     * 解析整条 Mixin 规格。
     *
     * @param mixClassName Mixin 类内部名（不可为空）
     * @param targets      {@code @Mixin(targets=...)} 原始目标名（不可为空；点分隔形式会归一化为斜杠内部名）
     * @param injections   注入点原始描述列表（不可为空列表之外的空元素；可为空列表）
     * @return 解析后的不可变规格
     * @throws ModParseException 任一字段缺失或取值非法
     */
    public static MixinSpec parse(String mixClassName, String targets,
                                 List<InjectSpecInput> injections) {
        if (mixClassName == null || mixClassName.trim().isEmpty()) {
            throw new ModParseException("Mixin 类名(mixClassName)为空");
        }
        String target = normalizeTarget(targets);
        List<InjectSpec> specs = new ArrayList<>();
        if (injections != null) {
            for (InjectSpecInput input : injections) {
                if (input == null) {
                    throw new ModParseException("注入点声明列表中存在空元素");
                }
                specs.add(parseInjection(input.methodName(), input.descriptor(),
                        input.at(), input.phase()));
            }
        }
        return new MixinSpec(mixClassName.trim(), target, specs);
    }

    /**
     * 解析单条注入规格。
     *
     * @param methodName 目标方法名（不可为空）
     * @param descriptor 目标方法描述符（不可为空）
     * @param at         注入点描述串（HEAD / RETURN）
     * @param phase      显式阶段描述串（BEFORE_TARGET / AFTER_TARGET），为空则按注入点派生
     * @return 解析后的注入规格
     * @throws ModParseException 任一字段缺失或取值非法
     */
    public static InjectSpec parseInjection(String methodName, String descriptor,
                                            String at, String phase) {
        if (methodName == null || methodName.trim().isEmpty()) {
            throw new ModParseException("注入点方法名(methodName)为空");
        }
        if (descriptor == null || descriptor.trim().isEmpty()) {
            throw new ModParseException("注入点方法描述符(descriptor)为空: " + methodName);
        }
        InjectPoint point = InjectPoint.fromString(at);
        MixinPhase resolvedPhase = resolvePhase(point, phase);
        return new InjectSpec(methodName.trim(), descriptor.trim(), point, resolvedPhase);
    }

    /**
     * 归一化目标内部名：去空白，点分隔转为斜杠分隔；intermediary 目标内部名先经注册表
     * 翻译为 obf 内部名，非 intermediary / 未命中恒等保留。
     *
     * @param targets 原始目标名
     * @return 翻译后的斜杠形式内部名
     * @throws ModParseException 目标名为空
     */
    public static String normalizeTarget(String targets) {
        if (targets == null || targets.trim().isEmpty()) {
            throw new ModParseException("Mixin 目标类型(targets)为空");
        }
        String internal = targets.trim().replace('.', '/');
        return ReflectionMapping.translateInternal(internal);
    }

    private static MixinPhase resolvePhase(InjectPoint point, String explicitPhase) {
        if (explicitPhase != null && !explicitPhase.trim().isEmpty()) {
            switch (explicitPhase.trim().toUpperCase()) {
                case "BEFORE_TARGET":
                    return MixinPhase.BEFORE_TARGET;
                case "AFTER_TARGET":
                    return MixinPhase.AFTER_TARGET;
                default:
                    throw new ModParseException("未知阶段(phase): \"" + explicitPhase.trim()
                            + "\"；仅支持 BEFORE_TARGET / AFTER_TARGET");
            }
        }
        return point == InjectPoint.HEAD ? MixinPhase.BEFORE_TARGET : MixinPhase.AFTER_TARGET;
    }
}
