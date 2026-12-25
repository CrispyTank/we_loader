package io.weloader.api.event;

/**
 * 事件基类。所有事件（内置事件与模组自定义事件）都继承本类。
 */
public abstract class Event {

    /** 事件发布者（可为 null）。 */
    private final Object source;

    /**
     * 构造事件。
     */
    protected Event() {
        this.source = null;
    }

    /**
     * 构造事件并指定发布者。
     *
     * @param source 发布者对象
     */
    protected Event(Object source) {
        this.source = source;
    }

    /**
     * @return 事件发布者，可能为 null
     */
    public Object getSource() {
        return source;
    }
}
