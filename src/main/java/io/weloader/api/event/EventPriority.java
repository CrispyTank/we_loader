package io.weloader.api.event;

/**
 * 事件订阅优先级常量。数值越大越先派发；同优先级保持注册顺序（稳定排序）。
 *
 * <p>优先级仅决定总线内订阅者的调用次序，不改变异常隔离语义：单个订阅者抛错
 * 仍被捕获记录，不影响其余订阅者。</p>
 */
public final class EventPriority {

    /** 最高优先级，最先派发。 */
    public static final int HIGHEST = 100;
    /** 高优先级。 */
    public static final int HIGH = 50;
    /** 普通优先级（默认）。 */
    public static final int NORMAL = 0;
    /** 低优先级。 */
    public static final int LOW = -50;
    /** 最低优先级，最后派发。 */
    public static final int LOWEST = -100;

    private EventPriority() {
    }

    /**
     * 规整优先级取值：超出区间的数值截断到边界。
     *
     * @param rank 原始优先级
     * @return 规整后的优先级
     */
    public static int clamp(int rank) {
        if (rank > HIGHEST) {
            return HIGHEST;
        }
        return Math.max(rank, LOWEST);
    }
}
