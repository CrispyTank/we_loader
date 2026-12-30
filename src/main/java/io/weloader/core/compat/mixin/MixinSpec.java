package io.weloader.core.compat.mixin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 一条 Mixin 的最小兼容规格：Mixin 类、目标类型与全部注入点声明。
 *
 * @param mixClassName         Mixin 类的内部名（如 {@code com/example/mixin/MixinFoo}）
 * @param targetInternalName   被混入目标类型的 JVM 内部名（{@code @Mixin(targets=...)} 解析结果）
 * @param injections           该 Mixin 声明的注入点规格（不可变列表）
 * @since 17
 */
public record MixinSpec(String mixClassName,
                        String targetInternalName,
                        List<InjectSpec> injections) {

    /** 规范构造：防御性拷贝并固化注入点列表。 */
    public MixinSpec {
        injections = Collections.unmodifiableList(new ArrayList<>(injections));
    }
}
