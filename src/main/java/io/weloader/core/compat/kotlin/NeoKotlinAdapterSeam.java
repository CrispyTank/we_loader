package io.weloader.core.compat.kotlin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * NeoForge Kotlin 语言适配位占位。
 *
 * <p>NeoForge 生态侧 Kotlin 模组的语言适配器接入与 Fabric 侧 FLK 链路不同：其适配器注册、
 * 模组元数据识别与运行时绑定均未在本加载器落地。本类仅保留挂接位与探针留痕，
 * 真实适配 {@code BLOCKED-on-real-MC}，待 NeoForge Kotlin 运行时与真实模组链路复核后接入。</p>
 */
public final class NeoKotlinAdapterSeam {

    private static final List<String> traces = Collections.synchronizedList(new ArrayList<>());

    private NeoKotlinAdapterSeam() {
    }

    /**
     * 预留登记位：声明 NeoForge 侧 Kotlin 适配器待挂载。调用仅记录留痕，不加载适配器类。
     *
     * @param adapterReference 适配器参考标识（类名/模组 id，仅留痕）
     */
    public static void register(String adapterReference) {
        traces.add("neoforge-kotlin adapter seam registered: " + adapterReference);
    }

    /**
     * @return 适配器是否已在 NeoForge 侧真正挂载。恒为 {@code false}（BLOCKED-on-real-MC）。
     */
    public static boolean isMounted() {
        return false;
    }

    /**
     * @return 占位登记留痕（不可变视图）
     */
    public static List<String> getTraces() {
        synchronized (traces) {
            return new ArrayList<>(traces);
        }
    }
}
