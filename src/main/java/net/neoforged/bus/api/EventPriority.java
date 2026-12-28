package net.neoforged.bus.api;

/**
 * 总线优先级门面。对应上游 {@code net.neoforged.bus.api.EventPriority}（bus 8.0.5）。
 *
 * <p>上游序位：{@code HIGHEST(0), HIGH(1), NORMAL(2), LOW(3), LOWEST(4)}，HIGHEST 最先执行。
 * WE 核心序位为「数值越大越先派发」，方向与上游相反；本门面在 {@link #rank()} 处做换算，
 * 核心序位常量本身不改。</p>
 */
public enum EventPriority {

    /** 最高优先级（上游序位 0，最先执行）。 */
    HIGHEST(io.weloader.api.event.EventPriority.HIGHEST),
    /** 高优先级（上游序位 1）。 */
    HIGH(io.weloader.api.event.EventPriority.HIGH),
    /** 普通优先级（上游序位 2，默认）。 */
    NORMAL(io.weloader.api.event.EventPriority.NORMAL),
    /** 低优先级（上游序位 3）。 */
    LOW(io.weloader.api.event.EventPriority.LOW),
    /** 最低优先级（上游序位 4，最后执行）。 */
    LOWEST(io.weloader.api.event.EventPriority.LOWEST);

    private final int rank;

    EventPriority(int rank) {
        this.rank = rank;
    }

    /**
     * @return 上游序位（0 最先，4 最后）
     */
    public int upstreamOrdinal() {
        return ordinal();
    }

    /**
     * @return 映射到 WE 核心的优先级数值（越大越先派发）；换算在门面层完成
     */
    public int rank() {
        return rank;
    }
}
