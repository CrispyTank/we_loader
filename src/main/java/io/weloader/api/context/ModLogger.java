package io.weloader.api.context;

/**
 * 模组侧日志门面。加载器内部实现，模组只面向本接口输出日志。
 */
public interface ModLogger {

    /**
     * 记录 INFO 日志。
     *
     * @param message 日志内容
     */
    void info(String message);

    /**
     * 记录 WARN 日志。
     *
     * @param message 日志内容
     */
    void warn(String message);

    /**
     * 记录 ERROR 日志。
     *
     * @param message 日志内容
     */
    void error(String message);
}
