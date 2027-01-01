package io.weloader.core.compat.spi;

import java.util.function.Supplier;

/**
 * 线程上下文类加载器（TCCL）切换支持（beta.9）。
 *
 * <p>模组入口解析/实例化（含静态 {@code <clinit>} 与 {@link java.util.ServiceLoader}）以及后续入口方法
 * 反射调用期间，TCCL 必须是模组自有加载器或 Fabric 聚合共享加载器，否则 ServiceLoader 按 TCCL 查找
 * 不到模组 jar 内 {@code META-INF/services/<接口>} provider。本工具保存旧 TCCL、切换目标、finally 恢复。</p>
 */
public final class TcclSupport {

    private TcclSupport() {
    }

    /**
     * 解析入口路径应使用的 TCCL：优先模组自有加载器，为空退共享聚合加载器，再为空保持当前 TCCL。
     *
     * @param modLoader      模组自有加载器（可为 null）
     * @param sharedFallback 聚合共享加载器（可为 null）
     * @return 应设置为 TCCL 的类加载器
     */
    public static ClassLoader resolve(ClassLoader modLoader, ClassLoader sharedFallback) {
        if (modLoader != null) {
            return modLoader;
        }
        if (sharedFallback != null) {
            return sharedFallback;
        }
        return Thread.currentThread().getContextClassLoader();
    }

    /**
     * 在指定类加载器作为 TCCL 期间执行动作；finally 无条件恢复原 TCCL。
     *
     * @param target 目标 TCCL；null 表示保持当前 TCCL
     * @param action 要执行的动作
     * @param <T>    返回类型
     * @return 动作返回值
     */
    public static <T> T with(ClassLoader target, Supplier<T> action) {
        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        ClassLoader next = target != null ? target : previous;
        Thread.currentThread().setContextClassLoader(next);
        try {
            return action.get();
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }
    }
}
