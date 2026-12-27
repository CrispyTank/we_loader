package io.weloader.bootstrap;

import io.weloader.inject.jvm.LoadingOverlayClassFileTransformer;
import io.weloader.inject.jvm.TitleScreenClassFileTransformer;

import java.lang.instrument.Instrumentation;

/**
 * Agent 运行时持有位：保存 JVM 传入的 {@link Instrumentation} 并注册 JVM 层 transformer。
 *
 * <p>premain 在 MC Main 之前执行，加载期 transformer 为主路径；若目标类已加载，
 * 允许后续通过 {@code retransformClasses} 补挂，本轮仅保留加载期路径。</p>
 */
public final class AgentRuntime {

    private static volatile Instrumentation instrumentation;
    private static volatile TitleScreenClassFileTransformer transformer;
    private static volatile LoadingOverlayClassFileTransformer overlayTransformer;

    private AgentRuntime() {
    }

    /**
     * 挂载 Agent：保存 Instrumentation 并注册标题屏 transformer。
     *
     * @param inst JVM 提供的 Instrumentation（测试路径下可能为 {@code null}）
     */
    public static synchronized void attach(Instrumentation inst) {
        instrumentation = inst;
        if (transformer == null) {
            transformer = new TitleScreenClassFileTransformer();
        }
        if (overlayTransformer == null) {
            overlayTransformer = new LoadingOverlayClassFileTransformer();
        }
        if (inst != null) {
            inst.addTransformer(transformer, false);
            inst.addTransformer(overlayTransformer, false);
        }
    }

    /**
     * @return JVM 传入的 Instrumentation；未挂载时为 {@code null}
     */
    public static Instrumentation getInstrumentation() {
        return instrumentation;
    }

    /**
     * @return 已注册的标题屏 transformer；未挂载时为 {@code null}
     */
    public static TitleScreenClassFileTransformer getTransformer() {
        return transformer;
    }

    /**
     * @return 已注册的启动加载屏 transformer；未挂载时为 {@code null}
     */
    public static LoadingOverlayClassFileTransformer getOverlayTransformer() {
        return overlayTransformer;
    }
}
