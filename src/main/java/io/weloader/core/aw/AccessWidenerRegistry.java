package io.weloader.core.aw;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 跨模组 Access Widener 聚合注册表。
 *
 * <p>模组元数据解析阶段，每个携带 {@code accessWidener} 资源的模组解析出一份
 * {@link AccessWidenerModel}，再通过 {@link #addSource(String, AccessWidenerModel)}
 * 归并到本注册表持有的共享模型。聚合规则确定性如下：</p>
 * <ul>
 *   <li><b>完全重复条目</b>（owner/类型/成员名/描述符/访问器全部一致）：去重，仅保留首条，
 *       留痕 DUP 记录。</li>
 *   <li><b>同成员不同访问器</b>：不去重，多条改写意图同时保留（可见性加宽与去 final 可叠加），
 *       留痕 COEXIST 记录；后续按 {@link AwAccessRewriter} 访客顺序组合生效。</li>
 *   <li><b>命名空间</b>：以首个非空命名空间为准；后续不同命名空间以 trace 记录，不做隐式重映射。</li>
 * </ul>
 *
 * <p>本类只做归并与留痕，不解析字节码；线程安全由 CopyOnWrite 列表保证。</p>
 */
public final class AccessWidenerRegistry {

    /** 归并留痕：来源模组、种类、明细。 */
    public record MergeTrace(String modId, String kind, String detail) {
    }

    private final List<String> sourceModIds = new ArrayList<>();
    private final List<AccessWidenerEntry> aggregated = new ArrayList<>();
    private final List<MergeTrace> traces = new ArrayList<>();
    private volatile String namespace = "named";

    /**
     * 归并一个模组解析出的 AW 模型。
     *
     * @param modId 来源模组 id（留痕用，可空）
     * @param model 解析得到的模型；null 视为空来源
     */
    public synchronized void addSource(String modId, AccessWidenerModel model) {
        if (model == null) {
            return;
        }
        String source = modId == null ? "<unknown>" : modId;
        if (!sourceModIds.contains(source)) {
            sourceModIds.add(source);
        }
        mergeNamespace(model.getNamespace());
        for (AccessWidenerEntry entry : model.getEntries()) {
            mergeEntry(source, entry);
        }
    }

    private void mergeNamespace(String incoming) {
        String norm = AccessWidenerModel.normalizeNamespace(incoming);
        String current = AccessWidenerModel.normalizeNamespace(this.namespace);
        if (!"named".equals(current) && !norm.equals(current)) {
            traces.add(new MergeTrace("<namespace>", "NAMESPACE",
                    "聚合模型命名空间=" + current + "，来源命名空间=" + norm + "，按原始命名空间匹配，不做隐式重映射"));
        } else if ("named".equals(current) && !"named".equals(norm)) {
            this.namespace = norm;
        }
    }

    private void mergeEntry(String source, AccessWidenerEntry entry) {
        int exactIndex = indexOf(entry, true);
        if (exactIndex >= 0) {
            traces.add(new MergeTrace(source, "DUP",
                    "重复条目已去重: " + describe(entry)));
            return;
        }
        int memberIndex = indexOf(entry, false);
        if (memberIndex >= 0) {
            AccessWidenerEntry existing = aggregated.get(memberIndex);
            traces.add(new MergeTrace(source, "COEXIST",
                    "同成员不同访问器，改写意图叠加保留: " + describe(entry)
                            + "（已有 " + existing.accessor() + "）"));
        }
        aggregated.add(entry);
    }

    private int indexOf(AccessWidenerEntry entry, boolean includeAccessor) {
        for (int i = 0; i < aggregated.size(); i++) {
            AccessWidenerEntry cur = aggregated.get(i);
            boolean sameMember = sameMember(cur, entry);
            if (includeAccessor) {
                if (sameMember && cur.accessor() == entry.accessor()) {
                    return i;
                }
            } else if (sameMember) {
                return i;
            }
        }
        return -1;
    }

    private static boolean sameMember(AccessWidenerEntry a, AccessWidenerEntry b) {
        return a.type() == b.type()
                && eq(a.owner(), b.owner())
                && eq(a.memberName(), b.memberName())
                && eq(a.descriptor(), b.descriptor());
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    /**
     * @return 当前聚合结果构成的不可变模型（每次调用新建，条目为实时快照）
     */
    public AccessWidenerModel aggregatedModel() {
        synchronized (this) {
            return new AccessWidenerModel(namespace, new ArrayList<>(aggregated));
        }
    }

    /**
     * @return 聚合条目总数
     */
    public synchronized int entryCount() {
        return aggregated.size();
    }

    /**
     * @return 已登记 AW 来源模组 id 不可变列表
     */
    public synchronized List<String> getSourceModIds() {
        return Collections.unmodifiableList(new ArrayList<>(sourceModIds));
    }

    /**
     * @return 归并留痕不可变列表
     */
    public synchronized List<MergeTrace> getTraces() {
        return Collections.unmodifiableList(new ArrayList<>(traces));
    }

    /**
     * @return 当前聚合命名空间
     */
    public String getNamespace() {
        return namespace;
    }

    private static String describe(AccessWidenerEntry e) {
        String member = e.memberName() == null ? "" : "#" + e.memberName() + " " + e.descriptor();
        return e.accessor() + " " + e.type() + " " + e.owner() + member;
    }

    /**
     * @param raw 原始命名空间（供外部归一化）
     * @return 归一化后的小写命名空间
     */
    public static String normalize(String raw) {
        return AccessWidenerModel.normalizeNamespace(raw);
    }
}
