package io.weloader.inject.jvm;

import io.weloader.bootstrap.AgentRuntime;

import java.lang.instrument.Instrumentation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * 已加载类二次挂载（{@code retransformClasses}）接缝。
 *
 * <p>加载期 transformer 只能在类首次定义前介入；对已加载类补挂/改写，需通过
 * {@link Instrumentation#retransformClasses(Class[])} 触发 JVM 重新走类文件转换管线。
 * 本接缝提供请求入口与探针留痕：持有真实 {@link Instrumentation} 时透传调用；未持有
 * （无头测试/离线环境）时记录 BLOCKED 留痕，不抛异常。</p>
 *
 * <p>真实已加载类的二次转换行为（重定义是否兼容、转换器二次命中、字段/方法结构变更约束）
 * 依赖真实 MC 类与 JVM 运行态，无头环境无法验证，标 {@code BLOCKED-on-real-MC}。</p>
 */
public final class RetransformSeam {

    /** 留痕记录：一次 retransform 请求。 */
    public record RetransformTrace(String className, boolean instrumentationAvailable,
                                   boolean executed, String note) {
    }

    private static final List<RetransformTrace> TRACES = Collections.synchronizedList(new ArrayList<>());

    private RetransformSeam() {
    }

    /**
     * 请求对已加载类做二次挂载。
     *
     * @param classes 已加载类数组；null/空直接返回
     * @return 是否真实调用了 {@code retransformClasses}（无 Instrumentation 时为 false）
     */
    public static boolean requestRetransform(Class<?>... classes) {
        if (classes == null || classes.length == 0) {
            return false;
        }
        Instrumentation inst = AgentRuntime.getInstrumentation();
        if (inst == null) {
            for (Class<?> c : classes) {
                TRACES.add(new RetransformTrace(name(c), false, false,
                        "无 Instrumentation，BLOCKED-on-real-MC"));
            }
            return false;
        }
        try {
            inst.retransformClasses(classes);
            for (Class<?> c : classes) {
                TRACES.add(new RetransformTrace(name(c), true, true, "已请求 retransformClasses"));
            }
            return true;
        } catch (Throwable t) {
            for (Class<?> c : classes) {
                TRACES.add(new RetransformTrace(name(c), true, false,
                        "retransform 失败: " + t.getMessage()));
            }
            return false;
        }
    }

    /**
     * 按类名登记二次挂载请求（无 Class 句柄的接缝位；无头环境仅留痕）。
     *
     * @param classNames 类内部名/全限定名集合
     */
    public static void requestRetransformByNames(Collection<String> classNames) {
        if (classNames == null || classNames.isEmpty()) {
            return;
        }
        Instrumentation inst = AgentRuntime.getInstrumentation();
        for (String name : classNames) {
            TRACES.add(new RetransformTrace(name, inst != null, false,
                    inst == null ? "无 Instrumentation，BLOCKED-on-real-MC"
                            : "类名位请求待解析为 Class 句柄"));
        }
    }

    /**
     * @return 历史 retransform 请求留痕（不可变视图）
     */
    public static List<RetransformTrace> getTraces() {
        synchronized (TRACES) {
            return new ArrayList<>(TRACES);
        }
    }

    /**
     * 清空留痕（测试隔离用）。
     */
    public static void clearTraces() {
        TRACES.clear();
    }

    private static String name(Class<?> c) {
        return c == null ? "<null>" : c.getName();
    }

    /**
     * 数组便捷包装（避免调用侧拼装数组）。
     *
     * @param classes 类集合
     * @return 是否真实调用了 retransformClasses
     */
    public static boolean requestRetransform(Collection<Class<?>> classes) {
        if (classes == null || classes.isEmpty()) {
            return false;
        }
        return requestRetransform(classes.toArray(new Class<?>[0]));
    }

    /** 保留 Arrays 引用位，便于后续扩展批量签名。 */
    static List<Class<?>> asList(Class<?>[] classes) {
        return classes == null ? List.of() : Arrays.asList(classes);
    }
}
