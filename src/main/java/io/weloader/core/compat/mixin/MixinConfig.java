package io.weloader.core.compat.mixin;

import java.util.List;

/**
 * 一条模组 {@code mixins.*.json} / {@code *.mixins.json} 配置的最小兼容模型（beta.9）。
 *
 * <p>本轮只落地配置解析、省略前缀拼全限定名与目标翻译；不在真实 MC 类上做字节改写，也不在方法体内
 * 定位注入点（保留 {@link MixinCompatAdapter} 的运行时边界声明）。</p>
 *
 * @param packageName        配置内 {@code package}（省略前缀基名，点分隔）
 * @param required           {@code required} 字段（缺省 true）
 * @param compatibilityLevel {@code compatibilityLevel} 字段（可为 null）
 * @param plugin             {@code plugin} 字段（可为 null）
 * @param entries            解析后的 Mixin 类条目（内部名，已走 intermediary→obf 翻译）
 * @since 17
 */
public record MixinConfig(String packageName,
                          boolean required,
                          String compatibilityLevel,
                          String plugin,
                          List<MixinEntry> entries) {

    /**
     * 单个 Mixin 类条目。
     *
     * @param mixinClassName Mixin 类 JVM 内部名（斜杠分隔，已翻译）
     * @param origin         来源列表标记：{@code mixins} / {@code common} / {@code client}
     */
    public record MixinEntry(String mixinClassName, String origin) {
    }

    /** 规范构造：防御性拷贝并固化条目列表。 */
    public MixinConfig {
        entries = List.copyOf(entries);
    }
}
