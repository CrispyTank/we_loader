package io.weloader.core.aw;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 访问加宽模型：命名空间 + 条目集合。
 *
 * <p>自研兼容结构：解析自单个 {@code .accesswidener} 文件；提供按目标类内部名检索条目。
 * 模型仅承载声明，不在本层做字节码改写。</p>
 */
public final class AccessWidenerModel {

    private final String namespace;
    private final List<AccessWidenerEntry> entries;

    /**
     * @param namespace 命名空间（{@code named}/{@code intermediary}）
     * @param entries   条目列表
     */
    public AccessWidenerModel(String namespace, List<AccessWidenerEntry> entries) {
        this.namespace = namespace == null ? "named" : namespace;
        this.entries = entries == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(entries));
    }

    /**
     * @return 命名空间
     */
    public String getNamespace() {
        return namespace;
    }

    /**
     * @return 全部条目（不可变视图）
     */
    public List<AccessWidenerEntry> getEntries() {
        return entries;
    }

    /**
     * 按目标类内部名检索条目。
     *
     * @param internalName 类内部名（斜杠分隔）
     * @return 命中条目列表
     */
    public List<AccessWidenerEntry> entriesForOwner(String internalName) {
        List<AccessWidenerEntry> out = new ArrayList<>();
        if (internalName == null) {
            return out;
        }
        String normalized = internalName.trim().replace('.', '/');
        for (AccessWidenerEntry entry : entries) {
            if (entry.owner().equals(normalized)) {
                out.add(entry);
            }
        }
        return out;
    }

    /**
     * 判断模型是否声明了给定类。
     *
     * @param internalName 类内部名
     * @return 有任意条目命中返回 true
     */
    public boolean declaresOwner(String internalName) {
        return !entriesForOwner(internalName).isEmpty();
    }

    /**
     * 全部条目归并出的改写动作列表（接缝层结构化意图，不含真实字节码改写）。
     *
     * @return 改写动作（不可变视图）
     */
    public List<AwRewriteAction> rewriteActions() {
        List<AwRewriteAction> out = new ArrayList<>();
        for (AccessWidenerEntry entry : entries) {
            out.add(AwRewriteAction.fromEntry(entry));
        }
        return Collections.unmodifiableList(out);
    }

    /**
     * 按目标类内部名检索改写动作。
     *
     * @param internalName 类内部名（斜杠或点分隔）
     * @return 命中动作列表
     */
    public List<AwRewriteAction> actionsForOwner(String internalName) {
        List<AwRewriteAction> out = new ArrayList<>();
        if (internalName == null) {
            return out;
        }
        String normalized = internalName.trim().replace('.', '/');
        for (AwRewriteAction action : rewriteActions()) {
            if (action.owner().equals(normalized)) {
                out.add(action);
            }
        }
        return out;
    }

    /**
     * 归一化命名空间串（小写）。
     *
     * @param raw 原始命名空间
     * @return 归一化结果
     */
    public static String normalizeNamespace(String raw) {
        if (raw == null || raw.isBlank()) {
            return "named";
        }
        return raw.trim().toLowerCase(Locale.ROOT);
    }
}
