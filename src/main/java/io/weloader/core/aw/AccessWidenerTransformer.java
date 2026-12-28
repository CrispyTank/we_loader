package io.weloader.core.aw;

import io.weloader.classloader.ClassByteTransformer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 访问加宽类转换接缝实现。
 *
 * <p>结构落地：挂载到模组加载器的 {@link ClassByteTransformer} 管线位；对命中模型声明的类
 * 记录留痕，当前字节直通（不修改访问符）。真实成员访问符改写（ASM 读写 public/protected/
 * final）依赖真实 MC 类结构与映射，BLOCKED-on-real-MC，无头环境不接入。</p>
 */
public final class AccessWidenerTransformer implements ClassByteTransformer {

    private final AccessWidenerModel model;
    private final List<String> touchedOwners = Collections.synchronizedList(new ArrayList<>());

    /**
     * @param model 访问加宽模型；null 视为空模型
     */
    public AccessWidenerTransformer(AccessWidenerModel model) {
        this.model = model == null ? new AccessWidenerModel("named", List.of()) : model;
    }

    @Override
    public byte[] transform(String internalName, byte[] original, ClassLoader loader) {
        if (model.declaresOwner(internalName)) {
            touchedOwners.add(internalName);
        }
        // 真实访问符改写 BLOCKED-on-real-MC：当前直通原始字节
        return original;
    }

    /**
     * @return 命中模型并经过接缝的类内部名（探针留痕，不可变视图）
     */
    public List<String> getTouchedOwners() {
        return Collections.unmodifiableList(touchedOwners);
    }

    /**
     * @return 挂载的访问加宽模型
     */
    public AccessWidenerModel getModel() {
        return model;
    }
}
