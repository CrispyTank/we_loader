package io.weloader.util;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 内部极简日志工具。
 *
 * <p>所有加载器代码统一走本工具输出，禁止裸用 {@code System.out} / {@code System.err}。
 * 每条日志带阶段前缀（{@code [BOOT] [DISCOVER] [LOAD] [INIT] [EVENT]}）与级别
 * （DEBUG / INFO / WARN / ERROR）。四条输出通道：</p>
 * <ul>
 *   <li>内存探针列表：四级全部保留，供测试断言调用序列；</li>
 *   <li>启动日志文件：追加写到 {@code <gameDir>/logs/we-loader-<version>.log}；</li>
 *   <li>控制台：保留 {@code System.out} 现状；</li>
 *   <li>级别阈值：可配，默认 DEBUG 全量输出。</li>
 * </ul>
 *
 * <p>文件打开/写入失败时自动降级为仅控制台，留痕且不打断游戏启动。本工具不全局 tee
 * {@code System.out/System.err}，MC/控制台杂散输出不在本轮落盘范围。</p>
 */
public final class Log {

    /** 级别：DEBUG 最细，ERROR 最粗。 */
    public static final int DEBUG = 0;
    public static final int INFO = 1;
    public static final int WARN = 2;
    public static final int ERROR = 3;

    private static final List<String> ENTRIES = Collections.synchronizedList(new ArrayList<>());
    private static volatile String stage = "BOOT";
    private static volatile int level = DEBUG;
    private static volatile String version = System.getProperty("weloader.version", "dev");
    private static volatile LogFileSink fileSink;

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
     * 设置输出级别阈值；低于阈值的级别不进控制台/文件，但仍进内存探针。
     *
     * @param threshold {@link #DEBUG}/{@link #INFO}/{@link #WARN}/{@link #ERROR}
     */
    public static void setLevel(int threshold) {
        level = threshold;
    }

    /**
     * 按名称设置级别阈值（接缝，便于配置/启动参数）。
     *
     * @param name DEBUG/INFO/WARN/ERROR，大小写不敏感；未知值回落 DEBUG
     */
    public static void setLevel(String name) {
        if (name == null) {
            return;
        }
        switch (name.trim().toUpperCase(Locale.ROOT)) {
            case "DEBUG" -> level = DEBUG;
            case "INFO" -> level = INFO;
            case "WARN" -> level = WARN;
            case "ERROR" -> level = ERROR;
            default -> level = DEBUG;
        }
    }

    /**
     * 设置加载器版本（用于日志文件名）。
     *
     * @param ver 版本串
     */
    public static void setVersion(String ver) {
        version = ver == null || ver.isBlank() ? "dev" : ver;
    }

    /**
     * 初始化文件落盘接收器（bootstrap 阶段尽早调用）。
     *
     * @param gameDir 游戏根目录；null 时按系统属性/user.dir 解析
     * @param ver     加载器版本（写入文件名）
     */
    public static synchronized void initFileSink(Path gameDir, String ver) {
        if (ver != null && !ver.isBlank()) {
            version = ver;
        }
        Path dir = gameDir == null ? resolveGameDir() : gameDir;
        fileSink = new LogFileSink(dir, version);
    }

    /**
     * 记录 DEBUG 级别日志。
     *
     * @param message 日志内容
     */
    public static void debug(String message) {
        emit(DEBUG, "DEBUG", message);
    }

    /**
     * 记录 INFO 级别日志。
     *
     * @param message 日志内容
     */
    public static void info(String message) {
        emit(INFO, "INFO", message);
    }

    /**
     * 记录 WARN 级别日志。
     *
     * @param message 日志内容
     */
    public static void warn(String message) {
        emit(WARN, "WARN", message);
    }

    /**
     * 记录 ERROR 级别日志。
     *
     * @param message 日志内容
     */
    public static void error(String message) {
        emit(ERROR, "ERROR", message);
    }

    private static void emit(int severity, String levelName, String message) {
        String line = String.format("[%s] [%s] %s", stage, levelName, message);
        // 内存探针保留全部级别，不受阈值裁剪。
        ENTRIES.add(line);
        if (severity < level) {
            return;
        }
        System.out.println(line);
        LogFileSink sink = fileSink;
        if (sink == null) {
            sink = new LogFileSink(resolveGameDir(), version);
            fileSink = sink;
        }
        sink.write(line);
    }

    /**
     * 解析游戏根目录：优先 JVM 传入的目录属性，回退 user.dir。
     *
     * @return 解析到的游戏根目录路径
     */
    public static Path resolveGameDir() {
        String[] candidates = {"weloader.gameDir", "gameDir", "minecraft.gameDirectory", "minecraft.gameDir"};
        for (String key : candidates) {
            String prop = System.getProperty(key);
            if (prop != null && !prop.isBlank()) {
                return Paths.get(prop);
            }
        }
        return Paths.get(System.getProperty("user.dir", "."));
    }

    /**
     * @return 当前文件接收器写入的日志路径；尚未打开为 null（探针用）
     */
    public static Path getLogFilePath() {
        LogFileSink sink = fileSink;
        return sink == null ? null : sink.getFilePath();
    }

    /**
     * @return 文件落盘失败原因不可变列表（探针用）
     */
    public static List<String> getFileSinkFailures() {
        LogFileSink sink = fileSink;
        return sink == null ? Collections.emptyList() : sink.getFailures();
    }

    /**
     * 关闭文件接收器（刷新/释放句柄）。
     */
    public static synchronized void closeFileSink() {
        LogFileSink sink = fileSink;
        if (sink != null) {
            sink.close();
        }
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
