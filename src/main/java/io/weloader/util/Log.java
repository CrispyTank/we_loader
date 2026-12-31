package io.weloader.util;

import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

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
 *
 * <p>游戏目录解析优先级：① JVM 系统属性（{@code weloader.gameDir} → {@code gameDir}
 * → {@code minecraft.gameDirectory} → {@code minecraft.gameDir}）；② 启动参数
 * （agent 参数 / main 参数里的 {@code --gameDir}、{@code --game-dir}，经覆盖接缝传入）；
 * ③ 回退 {@code user.dir}。</p>
 *
 * <p>版本号解析链路：① 加载器自身 jar Manifest 的 {@code Implementation-Version}；
 * ② 系统属性 {@code weloader.version}；③ 内置默认常量 {@link #DEFAULT_BUILD_VERSION}。</p>
 */
public final class Log {

    /** 级别：DEBUG 最细，ERROR 最粗。 */
    public static final int DEBUG = 0;
    public static final int INFO = 1;
    public static final int WARN = 2;
    public static final int ERROR = 3;

    /**
     * 内置默认版本号占位。产物实际由 jar Manifest 或 {@code weloader.version} 属性提供
     * 真实值；仅在两条来源均缺失时回落该常量，避免文件名出现不可识别的空值。
     */
    public static final String DEFAULT_BUILD_VERSION = "dev";

    private static final List<String> ENTRIES = Collections.synchronizedList(new ArrayList<>());
    private static volatile String stage = "BOOT";
    /**
     * 调试开关：读取 {@code weloader.debug} 系统属性；{@code false/0/off/disabled} 视为关闭，
     * 缺省（DEBUG 全量输出）视为开启。发布通道规则：调试开关开启时产物只能打 prerelease，
     * 关闭调试后才允许打 stable Release（由 {@code release.sh} 按同一开关派生 prerelease 标记）。
     */
    private static volatile boolean debugEnabled = parseDebugFlag(System.getProperty("weloader.debug"));
    private static volatile int level = debugEnabled ? DEBUG : INFO;
    private static volatile String version = resolveVersion();
    private static volatile Path gameDirOverride;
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
     * @return 调试开关是否开启（{@code weloader.debug} 缺省视为开启）
     */
    public static boolean isDebugEnabled() {
        return debugEnabled;
    }

    /**
     * 显式切换调试开关；关闭时把输出阈值抬高到 INFO（不主动降级既有更粗阈值），
     * 开启时回到 DEBUG 全量。发布通道：关闭调试后才允许打 stable Release。
     *
     * @param on 调试是否开启
     */
    public static void setDebugEnabled(boolean on) {
        debugEnabled = on;
        if (on) {
            level = DEBUG;
        } else if (level < INFO) {
            level = INFO;
        }
    }

    /**
     * 解析调试开关属性：{@code false/0/off/disabled}（大小写不敏感）视为关闭；其余含空值视为开启。
     *
     * @param raw 系统属性原始值，可为 null
     * @return 是否开启
     */
    private static boolean parseDebugFlag(String raw) {
        if (raw == null || raw.isBlank()) {
            return true;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "false", "0", "off", "disabled", "no" -> false;
            default -> true;
        };
    }

    /**
     * 设置加载器版本（用于日志文件名）；空白/ null 时按版本解析链路重新取值。
     *
     * @param ver 版本串
     */
    public static void setVersion(String ver) {
        version = ver == null || ver.isBlank() ? resolveVersion() : ver.trim();
    }

    /**
     * 初始化文件落盘接收器（bootstrap 阶段尽早调用）。
     *
     * @param gameDir 游戏根目录；null 时按系统属性/agent-arg/user.dir 解析
     * @param ver     加载器版本（写入文件名）；null/blank 时保留既有版本或走版本解析
     */
    public static synchronized void initFileSink(Path gameDir, String ver) {
        applyVersion(ver);
        Path dir = gameDir == null ? resolveGameDir() : gameDir;
        fileSink = new LogFileSink(dir, version);
    }

    /**
     * 重接文件落盘接收器：关闭当前文件句柄，按传入 gameDir/version 重新打开接收器。
     *
     * <p>用于 gameDir 在 Main 装配阶段才确定的场景（如 {@code CompatRegistry.setPaths}）：
     * 此前内存探针 {@link #ENTRIES} 不丢失，旧接收器句柄静默关闭。</p>
     *
     * @param gameDir 游戏根目录；null 时按 {@link #resolveGameDir()} 解析
     * @param ver     加载器版本；null/blank 时保留既有版本或走版本解析链路
     */
    public static synchronized void reinitFileSink(Path gameDir, String ver) {
        LogFileSink old = fileSink;
        if (old != null) {
            old.close();
        }
        applyVersion(ver);
        Path dir = gameDir == null ? resolveGameDir() : gameDir;
        fileSink = new LogFileSink(dir, version);
    }

    /**
     * 注入启动参数解析出的游戏目录覆盖接缝（agent 参数 / main 参数中的 {@code --gameDir}）。
     *
     * @param dir 游戏目录；null 清除覆盖
     */
    public static void setGameDirOverride(Path dir) {
        gameDirOverride = dir;
    }

    /**
     * 解析游戏根目录：JVM 属性优先，其次启动参数覆盖接缝，回退 user.dir。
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
        Path override = gameDirOverride;
        if (override != null) {
            return override;
        }
        return Paths.get(System.getProperty("user.dir", "."));
    }

    /**
     * 解析加载器版本：Manifest {@code Implementation-Version} → {@code weloader.version}
     * 属性 → {@link #DEFAULT_BUILD_VERSION}。任何读取失败安全跳过，不抛异常。
     *
     * @return 非空版本串
     */
    public static String resolveVersion() {
        return chainVersion(readManifestImplementationVersion(), System.getProperty("weloader.version"));
    }

    /**
     * 版本链路纯函数（可复用、可离线注入断言）：Manifest 值优先，其次属性值，空白按缺失处理。
     *
     * @param manifestVersion 从 Manifest 读到的 {@code Implementation-Version}，可为 null
     * @param propertyVersion {@code weloader.version} 属性值，可为 null
     * @return 命中的版本串，均缺失时回退 {@link #DEFAULT_BUILD_VERSION}
     */
    public static String chainVersion(String manifestVersion, String propertyVersion) {
        if (manifestVersion != null && !manifestVersion.isBlank()) {
            return manifestVersion.trim();
        }
        if (propertyVersion != null && !propertyVersion.isBlank()) {
            return propertyVersion.trim();
        }
        return DEFAULT_BUILD_VERSION;
    }

    /**
     * 从加载器自身 jar 的 Manifest 读取 {@code Implementation-Version}；读取失败返回 null。
     *
     * <p>边界：IDE/测试展开目录（classes 目录）场景无 Manifest 可读，安全跳过；离线 harness
     * 不便构造合成 CodeSource，合成 manifest 场景由 {@link #chainVersion} 直接喂值断言。</p>
     */
    private static String readManifestImplementationVersion() {
        try {
            var codeSource = Log.class.getProtectionDomain().getCodeSource();
            if (codeSource == null || codeSource.getLocation() == null) {
                return null;
            }
            URI uri = codeSource.getLocation().toURI();
            File file = locateJarFile(uri);
            if (file == null || !file.isFile()) {
                return null;
            }
            try (JarFile jar = new JarFile(file)) {
                Manifest manifest = jar.getManifest();
                if (manifest == null) {
                    return null;
                }
                String v = manifest.getMainAttributes().getValue("Implementation-Version");
                return v == null || v.isBlank() ? null : v.trim();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private static File locateJarFile(URI uri) {
        try {
            String scheme = uri.getScheme();
            if ("jar".equals(scheme)) {
                String ssp = uri.getSchemeSpecificPart();
                int bang = ssp.indexOf("!/");
                String inner = bang >= 0 ? ssp.substring(0, bang) : ssp;
                return Paths.get(URI.create(inner)).toFile();
            }
            return Paths.get(uri).toFile();
        } catch (Throwable t) {
            return null;
        }
    }

    private static void applyVersion(String ver) {
        if (ver != null && !ver.isBlank()) {
            version = ver.trim();
        } else if (version == null || version.isBlank() || DEFAULT_BUILD_VERSION.equals(version)) {
            version = resolveVersion();
        }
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

    /**
     * 记录 ERROR 级别日志并附加完整堆栈轨迹（取证探针）。
     *
     * <p>堆栈随每条帧逐行写入内存探针与文件接收器；调试关闭时仅首行进控制台，避免稳定包
     * 日志被噪声淹没。堆栈中的 intermediary 类名保留原文，供离线归类断点层级。</p>
     *
     * @param message 首行说明
     * @param t       原始异常；null 时按空消息处理
     */
    public static void error(String message, Throwable t) {
        emit(ERROR, "ERROR", message);
        if (t == null) {
            return;
        }
        java.io.StringWriter writer = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(writer));
        String[] frames = writer.toString().split("\n");
        for (String frame : frames) {
            emit(ERROR, "ERROR", "    at " + frame);
        }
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
     * @return 当前文件接收器写入的日志路径；尚未打开为 null（探针用）
     */
    public static Path getLogFilePath() {
        LogFileSink sink = fileSink;
        return sink == null ? null : sink.getFilePath();
    }

    /** 包内接缝：把当前文件接收器暴露给旁路 tee（不经 emit 二次加前缀）。 */
    static LogFileSink internalFileSink() {
        return fileSink;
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
