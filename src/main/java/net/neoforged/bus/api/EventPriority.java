package net.neoforged.bus.api;

/**
 * 总线优先级门面。对应 NeoForge {@code net.neoforged.bus.api.EventPriority}。
 *
 * <p>自研兼容实现：序位映射到 WE 核心 {@code EventPriority} 数值（数值越大越先派发）；
 * 上游常量精确序位待 EventBus 源码复核（BLOCKERS 已标注）。</p>
 */
public enum EventPriority {

    /** 最高优先级。 */
    HIGHEST(io.weloader.api.event.EventPriority.HIGHEST),
    /** 高优先级。 */
    HIGH(io.weloader.api.event.EventPriority.HIGH),
    /** 普通优先级（默认）。 */
    NORMAL(io.weloader.api.event.EventPriority.NORMAL),
    /** 低优先级。 */
    LOW(io.weloader.api.event.EventPriority.LOW),
    /** 最低优先级。 */
    LOWEST(io.weloader.api.event.EventPriority.LOWEST);

    private final int rank;

    EventPriority(int rank) {
        this.rank = rank;
    }

    /**
     * @return 映射到 WE 核心的优先级数值（越大越先派发）
     */
    public int rank() {
        return rank;
    }
}
