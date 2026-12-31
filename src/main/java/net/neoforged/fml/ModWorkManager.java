package net.neoforged.fml;

import java.util.concurrent.Executor;

/**
 * 模组加载工作调度门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.ModWorkManager}。
 *
 * <p>自研兼容实现：执行器接口与静态工厂签名按 1.20.1 上游源码对齐。并行线程池规模、
 * 线程命名与 ForkJoin 接线待真实加载链路复核（BLOCKED-on-real-MC）。</p>
 */
public final class ModWorkManager {

    private ModWorkManager() {
    }

    /**
     * 可自驱动执行器。
     */
    public interface DrivenExecutor extends Executor {

        /**
         * @return 是否由执行器自驱动（无需外部 ticker 推进）
         */
        boolean selfDriven();

        /**
         * 驱动执行一个待办任务。
         *
         * @return 本次是否执行了任务
         */
        boolean driveOne();

        /**
         * 推进执行器；非自驱动时由 ticker 循环驱动。
         *
         * @param ticker 外部推进回调
         */
        default void drive(Runnable ticker) {
            // 占位接缝；真实任务队列 BLOCKED-on-real-MC
        }
    }

    private static DrivenExecutor syncExecutor;

    /**
     * @return 同步执行器（串行队列）
     */
    public static DrivenExecutor syncExecutor() {
        if (syncExecutor == null) {
            syncExecutor = new DrivenExecutor() {
                @Override
                public boolean selfDriven() {
                    return false;
                }

                @Override
                public boolean driveOne() {
                    return false;
                }

                @Override
                public void execute(Runnable command) {
                    // 占位接缝
                }
            };
        }
        return syncExecutor;
    }

    /**
     * 包装外部执行器为可驱动执行器。
     *
     * @param executor 被包装执行器
     * @return 可驱动执行器
     */
    public static DrivenExecutor wrappedExecutor(Executor executor) {
        return new DrivenExecutor() {
            @Override
            public boolean selfDriven() {
                return true;
            }

            @Override
            public boolean driveOne() {
                return false;
            }

            @Override
            public void execute(Runnable command) {
                if (executor != null) {
                    executor.execute(command);
                }
            }
        };
    }

    /**
     * @return 并行加载执行器（ForkJoinPool 占位）
     */
    public static Executor parallelExecutor() {
        return syncExecutor();
    }
}
