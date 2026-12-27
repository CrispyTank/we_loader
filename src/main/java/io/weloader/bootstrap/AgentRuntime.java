package io.weloader.bootstrap;

import io.weloader.inject.jvm.WeaveJvmTransformer;

import java.lang.instrument.Instrumentation;

/**
 * Agent 运行时持有位：保存 JVM 传入的 {@link Instrumentation} 并注册 JVM 层 transformer。
 *
 * <p>premain 在 MC Main 之前执行，加载期 transformer 为主路径；若目标类已加载，
 * 允许后续通过 {@code retransformClasses} 补挂，本轮仅保留加载期路径。JVM 侧只挂
 * 一条由 weave 管线驱动的 {@link WeaveJvmTransformer}，两条真实 MC 钩子绑定在其内部框架登记。</p>
 */
public final class AgentRuntime {

    private static volatile Instrumentation instrumentation;
    private static volatile WeaveJvmTransformer jvmTransformer;

    private AgentRuntime() {
    }

    /**
     * 挂载 Agent：保存 Instrumentation 并注册 weave 管线 transformer。
     *
     * @param inst JVM 提供的 Instrumentation（测试路径下可能为 {@code null}）
     */
    public static synchronized void attach(Instrumentation inst) {
        instrumentation = inst;
        if (jvmTransformer == null) {
            jvmTransformer = new WeaveJvmTransformer();
        }
        if (inst != null) {
            inst.addTransformer(jvmTransformer, false);
        }
    }

    /**
     * @return JVM 传入的 Instrumentation；未挂载时为 {@code null}
     */
    public static Instrumentation getInstrumentation() {
        return instrumentation;
    }

    /**
     * @return 已注册的 weave 管线 JVM transformer；未挂载时为 {@code null}
     */
    public static WeaveJvmTransformer getJvmTransformer() {
        return jvmTransformer;
    }
}
