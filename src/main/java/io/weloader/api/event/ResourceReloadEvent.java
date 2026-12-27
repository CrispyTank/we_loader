package io.weloader.api.event;

/**
 * 资源重载事件：资源/数据包重载时机派发（对应 MC 资源 reload 语义，待世界挂接）。
 *
 * <p>订阅者可在处理中标注取消，阻止下游应用本次重载结果；取消标志不中断总线派发。</p>
 */
public final class ResourceReloadEvent extends CancelableEvent {

    /** 重载原因（可读描述，可为空）。 */
    private final String reason;

    /**
     * 构造资源重载事件。
     *
     * @param reason 重载原因，可为 null
     */
    public ResourceReloadEvent(String reason) {
        this.reason = reason == null ? "" : reason;
    }

    /**
     * @return 重载原因（可读描述，缺省为空串）
     */
    public String getReason() {
        return reason;
    }
}
