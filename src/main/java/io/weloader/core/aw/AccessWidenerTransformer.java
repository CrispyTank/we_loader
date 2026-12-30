package io.weloader.core.aw;

import io.weloader.classloader.ClassByteTransformer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Access Widener 字节码转换器：对命中 owner 的类套用 {@link AwAccessRewriter} 的访问符加宽。
 *
 * <p>支持两种模型来源：</p>
 * <ul>
 *   <li>固定模型（旧接缝，单模型快照）；</li>
 *   <li>聚合注册表 {@link AccessWidenerRegistry}（真实链路：每帧读取当前聚合结果，
 *       后续模组补登的 AW 条目同样生效）。</li>
 * </ul>
 *
 * <p>rename（成员改名）本轮不落地字节：单类内同名同步与跨类引用更新均超出本轮范围，
 * 仅登记留痕并跳过；命名空间解析默认按模型原始名匹配，注入 {@link Function} 解析器后
 * 可做 intermediary/obf 换算，解析不到的目标安全跳过并留痕，不抛裸异常。</p>
 */
public final class AccessWidenerTransformer implements ClassByteTransformer {

    /** 留痕记录：一次命中类上的单个改写意图。 */
    public record ActionTrace(String owner, AwRewriteAction.Kind kind,
                              AccessWidenerEntry.TargetType target, String memberName,
                              String descriptor, String detail) {
    }

    private final AccessWidenerModel fixedModel;
    private final AccessWidenerRegistry registry;
    private final List<String> touchedOwners = Collections.synchronizedList(new ArrayList<>());
    private final List<ActionTrace> actionTraces = Collections.synchronizedList(new ArrayList<>());

    /** 真实链路挂载标记：由加载器/适配器挂载成功后置位。 */
    private volatile boolean mounted;
    /** 命名空间名解析器：入参为原始内部名，返回换算后内部名；返回 null 表示解析失败。 */
    private volatile Function<String, String> nameResolver = Function.identity();

    /**
     * 固定模型构造（旧接缝）。
     *
     * @param model 解析得到的模型；null 视为空模型
     */
    public AccessWidenerTransformer(AccessWidenerModel model) {
        this.fixedModel = model == null ? new AccessWidenerModel("named", List.of()) : model;
        this.registry = null;
    }

    /**
     * 聚合注册表构造（真实链路）。
     *
     * @param registry 跨模组 AW 聚合注册表；null 视为空来源
     */
    public AccessWidenerTransformer(AccessWidenerRegistry registry) {
        this.registry = registry;
        this.fixedModel = registry == null ? new AccessWidenerModel("named", List.of()) : null;
    }

    /**
     * 置位/清除真实链路挂载标记。
     *
     * @param mounted 是否已挂载到真实加载器管线
     */
    public void markMounted(boolean mounted) {
        this.mounted = mounted;
    }

    /**
     * 注入命名空间名解析器（可选）。默认恒等映射。
     *
     * @param resolver 内部名换算函数；null 恢复恒等映射
     */
    public void setNameResolver(Function<String, String> resolver) {
        this.nameResolver = resolver == null ? Function.identity() : resolver;
    }

    /**
     * 反映当前链路真实挂载状态：已挂载到加载器、且当前聚合/固定模型非空时返回 true。
     * 未挂载的独立测试实例一律返回 false（旧接缝语义保持不变）。
     *
     * @return 真实改写链路是否已挂载
     */
    public boolean isRealBytecodeRewriteEnabled() {
        return mounted && currentModel().getEntries().size() > 0;
    }

    @Override
    public byte[] transform(String internalName, byte[] original, ClassLoader loader) {
        AccessWidenerModel model = currentModel();
        List<AwRewriteAction> allActions = model.actionsForOwner(internalName);
        if (allActions.isEmpty()) {
            return original;
        }

        // 命名空间解析：把 owner 经解析器换算；解析失败（null）则该 owner 跳过并留痕。
        String resolvedOwner = nameResolver.apply(internalName);
        if (resolvedOwner == null) {
            actionTraces.add(new ActionTrace(internalName, null, null, null, null,
                    "命名空间解析失败，目标安全跳过"));
            return original;
        }

        List<AwRewriteAction> byteActions = new ArrayList<>();
        touchedOwners.add(internalName);
        for (AwRewriteAction action : allActions) {
            if (action.kind() == AwRewriteAction.Kind.RENAME_MEMBER) {
                // rename 本轮不落地字节，仅留痕（单类内同步与跨类引用更新超出本轮范围）。
                actionTraces.add(new ActionTrace(action.owner(), action.kind(), action.target(),
                        action.memberName(), action.descriptor(),
                        "rename 本轮不落地字节：" + action.detail()));
                continue;
            }
            byteActions.add(action);
            actionTraces.add(new ActionTrace(action.owner(), action.kind(), action.target(),
                    action.memberName(), action.descriptor(), action.detail()));
        }

        if (byteActions.isEmpty()) {
            // 仅 rename 意图：无字节改动，原样直通。
            return original;
        }
        return AwAccessRewriter.apply(original, byteActions);
    }

    private AccessWidenerModel currentModel() {
        return registry != null ? registry.aggregatedModel() : fixedModel;
    }

    /**
     * @return 已被本转换器命中的 owner 不可变列表
     */
    public List<String> getTouchedOwners() {
        return Collections.unmodifiableList(touchedOwners);
    }

    /**
     * @return 改写/跳过留痕不可变列表
     */
    public List<ActionTrace> getActionTraces() {
        synchronized (actionTraces) {
            return new ArrayList<>(actionTraces);
        }
    }

    /**
     * @return 固定模型；注册表模式返回 null
     */
    public AccessWidenerModel getModel() {
        return fixedModel;
    }

    /**
     * @return 聚合注册表；固定模型模式返回 null
     */
    public AccessWidenerRegistry getRegistry() {
        return registry;
    }
}
