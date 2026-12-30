package io.weloader.core.aw;

import io.weloader.classloader.ClassByteTransformer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 访问加宽类转换接缝实现。
 *
 * <p>结构落地：挂载到模组加载器的 {@link ClassByteTransformer} 管线位；对命中模型声明的类，
 * 把条目归并为 {@link AwRewriteAction} 并记录探针留痕（类/字段/方法三类动作各可追溯）。
 * 访问标志改写由 {@link AwAccessRewriter} 以 ASM 落地（public 提升 / 去 final / 可变字段），
 * 合成类上离线可验。</p>
 *
 * <p>真实成员访问符改写在真实 MC 类上的兼容性（父类可见性、桥接方法、接口默认方法、
 * 官方映射）依赖真实 MC 类结构，无头环境无法验证，标 {@code BLOCKED-on-real-MC}：
 * {@link #isRealBytecodeRewriteEnabled()} 恒为 {@code false}，表示运行链路未在真实 MC 类上
 * 挂载改写。管线挂接点：本类实现 {@link ClassByteTransformer}，由模组加载器在类定义前
 * 接入；接入 weave/loader 主转换链路的登记位保留在加载器装配层。</p>
 */
public final class AccessWidenerTransformer implements ClassByteTransformer {

    /** 留痕记录：一次命中类上的单个改写意图。 */
    public record ActionTrace(String owner, AwRewriteAction.Kind kind,
                              AccessWidenerEntry.TargetType target, String memberName,
                              String descriptor, String detail) {
    }

    private final AccessWidenerModel model;
    private final List<String> touchedOwners = Collections.synchronizedList(new ArrayList<>());
    private final List<ActionTrace> actionTraces = Collections.synchronizedList(new ArrayList<>());

    /**
     * @param model 访问加宽模型；null 视为空模型
     */
    public AccessWidenerTransformer(AccessWidenerModel model) {
        this.model = model == null ? new AccessWidenerModel("named", List.of()) : model;
    }

    /**
     * 真实字节码改写是否已启用。无头环境恒为 {@code false}（BLOCKED-on-real-MC）。
     *
     * @return false
     */
    public boolean isRealBytecodeRewriteEnabled() {
        return false;
    }

    @Override
    public byte[] transform(String internalName, byte[] original, ClassLoader loader) {
        List<AwRewriteAction> actions = model.actionsForOwner(internalName);
        if (!actions.isEmpty()) {
            touchedOwners.add(internalName);
            for (AwRewriteAction action : actions) {
                actionTraces.add(new ActionTrace(action.owner(), action.kind(), action.target(),
                        action.memberName(), action.descriptor(), action.detail()));
            }
            return AwAccessRewriter.apply(original, actions);
        }
        // 无命中动作直通原始字节
        return original;
    }

    /**
     * @return 命中模型并经过接缝的类内部名（探针留痕，不可变视图）
     */
    public List<String> getTouchedOwners() {
        return Collections.unmodifiableList(touchedOwners);
    }

    /**
     * @return 归并出的改写动作留痕（类/字段/方法，不可变视图）
     */
    public List<ActionTrace> getActionTraces() {
        synchronized (actionTraces) {
            return new ArrayList<>(actionTraces);
        }
    }

    /**
     * @return 挂载的访问加宽模型
     */
    public AccessWidenerModel getModel() {
        return model;
    }
}
