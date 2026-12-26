package io.weloader.ui;

import io.weloader.mod.ModContainer;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 内置 MOD 菜单视图模型：把已加载容器翻译为只读展示记录。
 *
 * <p>纯 Java 实现，不引用任何 MC 类型；空列表/空字段输入不抛异常。</p>
 */
public final class ModMenuViewModel {

    private static final String BLANK = "—";

    private ModMenuViewModel() {
    }

    /**
     * 遍历容器产出只读视图记录。
     *
     * @param containers 已加载模组容器列表（可为 {@code null} 或空）
     * @return 视图记录列表（不可变顺序；输入为空时返回空列表）
     */
    public static List<ModViewEntry> build(List<ModContainer> containers) {
        if (containers == null || containers.isEmpty()) {
            return Collections.emptyList();
        }
        List<ModViewEntry> entries = new ArrayList<>();
        for (ModContainer container : containers) {
            if (container == null) {
                continue;
            }
            ModMetadata meta = container.getMetadata();
            if (meta == null) {
                continue;
            }
            entries.add(new ModViewEntry(
                    blank(meta.getId()),
                    blank(meta.getName()),
                    blank(meta.getVersion()),
                    blank(meta.getAuthors()),
                    blank(meta.getDescription()),
                    sourceLabel(meta.getSource())));
        }
        return Collections.unmodifiableList(entries);
    }

    /**
     * 来源枚举到展示标签的映射。
     *
     * @param source 模组来源枚举
     * @return 展示标签；未知来源归一为通用标签
     */
    public static String sourceLabel(ModSource source) {
        if (source == null) {
            return "未知来源";
        }
        return switch (source) {
            case WE -> "WE Loader（原生）";
            case FABRIC -> "兼容 Fabric";
            case NEOFORGE -> "兼容 NeoForge";
        };
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? BLANK : value.trim();
    }
}
