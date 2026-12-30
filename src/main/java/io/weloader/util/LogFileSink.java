package io.weloader.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 启动日志文件落盘接收器。
 *
 * <p>把加载器自身日志追加写到 {@code <gameDir>/logs/we-loader-<version>.log}。
 * 文件按需懒打开，每行 flush；打开或写入失败时接收器自动降级为禁用状态，
 * 仅保留控制台输出并把失败原因记入失败探针，绝不因日志故障打断游戏启动。</p>
 *
 * <p>本接收器不接管 {@code System.out/System.err} 的全局 tee：MC 与控制台杂散输出
 * 存在重复/阻塞风险，本轮边界为「只保证加载器自身日志全量落盘」。</p>
 */
final class LogFileSink {

    private final List<String> failures = Collections.synchronizedList(new ArrayList<>());
    private final Path gameDir;
    private final String version;
    private volatile Path filePath;
    private volatile BufferedWriter writer;
    private volatile boolean disabled;

    /**
     * @param gameDir 游戏根目录；null 时由调用方解析后传入
     * @param version 加载器版本（写入文件名）
     */
    LogFileSink(Path gameDir, String version) {
        this.gameDir = gameDir;
        this.version = version == null || version.isBlank() ? "dev" : version;
    }

    /**
     * 追加写一行日志；失败降级并留痕，不抛异常。
     *
     * @param line 已格式化日志行
     */
    synchronized void write(String line) {
        if (disabled) {
            return;
        }
        try {
            ensureOpen();
            if (writer != null) {
                writer.write(line);
                writer.newLine();
                writer.flush();
            }
        } catch (Throwable t) {
            disabled = true;
            String reason = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            failures.add(reason);
            closeQuietly();
        }
    }

    private void ensureOpen() throws IOException {
        if (writer != null) {
            return;
        }
        Path logsDir = gameDir.resolve("logs");
        Files.createDirectories(logsDir);
        filePath = logsDir.resolve("we-loader-" + version + ".log");
        writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /**
     * @return 已解析到的日志文件路径；尚未打开时为 null
     */
    Path getFilePath() {
        return filePath;
    }

    /**
     * @return 落盘失败原因不可变列表（探针用）
     */
    List<String> getFailures() {
        synchronized (failures) {
            return new ArrayList<>(failures);
        }
    }

    /**
     * 关闭文件句柄；失败静默忽略。
     */
    synchronized void close() {
        closeQuietly();
    }

    private void closeQuietly() {
        if (writer != null) {
            try {
                writer.close();
            } catch (IOException ignored) {
                // 关闭失败不阻断流程
            }
            writer = null;
        }
    }
}
