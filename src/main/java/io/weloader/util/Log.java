package io.weloader.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 内部极简日志工具。
 *
 * <p>所有加载器代码统一走本工具输出，禁止裸用 {@code System.out} / {@code System.err}。
 * 每条日志带阶段前缀（{@code [BOOT] [DISCOVER] [LOAD] [INIT] [EVENT]}）与级别
 * （INFO / WARN / ERROR）。同时保留内存探针列表，供测试套件断言调用序列。</p>
 */
public final class Log {

    private static final List<String> ENTRIES = Collections.synchronizedList(new ArrayList<>());
    private static volatile String stage = "BOOT";

    private Log() {
    }

    /**
     * 设置当前阶段前缀。
     *
     * @param tag 阶段标签，例如 {@code DISCOVER}
     */
    public static void setStage(String tag) {
        stage = tag == null ? "BOOT" : tag;
    }

    /**
     * 记录 INFO 级别日志。
     *
     * @param message 日志内容
     */
    public static void info(String message) {
        emit("INFO", message);
    }

    /**
     * 记录 WARN 级别日志。
     *
     * @param message 日志内容
     */
    public static void warn(String message) {
        emit("WARN", message);
    }

    /**
     * 记录 ERROR 级别日志。
     *
     * @param message 日志内容
     */
    public static void error(String message) {
        emit("ERROR", message);
    }

    private static void emit(String level, String message) {
        String line = String.format("[%s] [%s] %s", stage, level, message);
        ENTRIES.add(line);
        System.out.println(line);
    }

    /**
     * 读取内存中全部日志条目（探针用，返回拷贝）。
     *
     * @return 日志行列表
     */
    public static List<String> getEntries() {
        synchronized (ENTRIES) {
            return new ArrayList<>(ENTRIES);
        }
    }

    /**
     * 清空内存探针列表（测试隔离用）。
     */
    public static void clear() {
        synchronized (ENTRIES) {
            ENTRIES.clear();
        }
    }
}
