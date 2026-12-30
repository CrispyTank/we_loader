package io.weloader.test;

import io.weloader.util.Log;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 日志分级与启动日志文件落盘离线校验：四级落文件、游戏目录解析（属性优先/回退 user.dir）、
 * 写失败降级留痕、阈值裁剪、未命中/异常不阻断。真实 MC 真机行为仍 BLOCKED-on-real-MC。
 */
public final class LogSinkChecks {

    private LogSinkChecks() {
    }

    public static void run() throws Exception {
        checkLevelsWrittenToFile();
        checkGameDirResolution();
        checkWriteFailureFallback();
        checkThresholdFilter();
    }

    private static void checkLevelsWrittenToFile() throws Exception {
        Path tmp = Files.createTempDirectory("log-sink-levels");
        try {
            Log.clear();
            Log.initFileSink(tmp, "test-ver");
            Log.debug("调试探针消息");
            Log.info("信息探针消息");
            Log.warn("警告探针消息");
            Log.error("错误探针消息");
            Log.closeFileSink();

            Path logFile = tmp.resolve("logs/we-loader-test-ver.log");
            TestSuite.recordCheck(Files.exists(logFile), "启动日志文件已创建: " + logFile);
            List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            TestSuite.recordCheck(lines.stream().anyMatch(l -> l.contains("[DEBUG]") && l.contains("调试探针消息")),
                    "DEBUG 级落盘到启动日志文件");
            TestSuite.recordCheck(lines.stream().anyMatch(l -> l.contains("[INFO]") && l.contains("信息探针消息")),
                    "INFO 级落盘到启动日志文件");
            TestSuite.recordCheck(lines.stream().anyMatch(l -> l.contains("[WARN]") && l.contains("警告探针消息")),
                    "WARN 级落盘到启动日志文件");
            TestSuite.recordCheck(lines.stream().anyMatch(l -> l.contains("[ERROR]") && l.contains("错误探针消息")),
                    "ERROR 级落盘到启动日志文件");

            // 内存探针四级都保留
            TestSuite.recordCheck(Log.getEntries().stream().anyMatch(l -> l.contains("[DEBUG]")),
                    "DEBUG 条目进入内存探针");
            TestSuite.recordCheck(Log.getEntries().stream().anyMatch(l -> l.contains("[ERROR]")),
                    "ERROR 条目进入内存探针");
        } finally {
            Log.closeFileSink();
        }
    }

    private static void checkGameDirResolution() throws Exception {
        String saved = System.getProperty("weloader.gameDir");
        try {
            Path explicit = Files.createTempDirectory("log-sink-explicit");
            System.setProperty("weloader.gameDir", explicit.toString());
            TestSuite.recordCheck(explicit.equals(Log.resolveGameDir()),
                    "游戏目录优先解析 JVM 属性 weloader.gameDir");

            System.clearProperty("weloader.gameDir");
            System.clearProperty("gameDir");
            System.clearProperty("minecraft.gameDirectory");
            System.clearProperty("minecraft.gameDir");
            Path fallback = Log.resolveGameDir();
            TestSuite.recordCheck(fallback != null && !fallback.toString().isBlank(),
                    "无属性时回退 user.dir 解析到游戏目录");
        } finally {
            if (saved != null) {
                System.setProperty("weloader.gameDir", saved);
            } else {
                System.clearProperty("weloader.gameDir");
            }
        }
    }

    private static void checkWriteFailureFallback() throws Exception {
        // 用一个普通文件充当游戏根目录，logs 子目录无法创建 → 落盘失败应降级留痕、不抛异常。
        Path blocked = Files.createTempFile("log-sink-blocked", "notdir");
        try {
            Log.clear();
            Log.initFileSink(blocked, "fail-ver");
            Log.info("落盘失败降级探针");
            Log.closeFileSink();

            TestSuite.recordCheck(!Log.getFileSinkFailures().isEmpty(),
                    "文件落盘失败原因已留痕（不阻断启动）");
            TestSuite.recordCheck(Log.getEntries().stream().anyMatch(l -> l.contains("落盘失败降级探针")),
                    "落盘失败后内存探针仍保留日志");
        } finally {
            Files.deleteIfExists(blocked);
            Log.closeFileSink();
        }
    }

    private static void checkThresholdFilter() throws Exception {
        Path tmp = Files.createTempDirectory("log-sink-threshold");
        try {
            Log.clear();
            Log.setLevel(Log.WARN);
            Log.initFileSink(tmp, "thr-ver");
            Log.debug("阈值裁剪调试");
            Log.info("阈值裁剪信息");
            Log.warn("阈值裁剪警告");
            Log.closeFileSink();
            // 回到 DEBUG 阈值，避免 recordCheck 的 INFO 回执被阈值裁剪隐藏。
            Log.setLevel(Log.DEBUG);

            Path logFile = tmp.resolve("logs/we-loader-thr-ver.log");
            List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            TestSuite.recordCheck(lines.stream().noneMatch(l -> l.contains("[DEBUG]")),
                    "阈值 WARN 时 DEBUG 不进文件");
            TestSuite.recordCheck(lines.stream().noneMatch(l -> l.contains("[INFO]")),
                    "阈值 WARN 时 INFO 不进文件");
            TestSuite.recordCheck(lines.stream().anyMatch(l -> l.contains("[WARN]")),
                    "阈值 WARN 时 WARN 进文件");
            // 内存探针仍保留 DEBUG/INFO
            TestSuite.recordCheck(Log.getEntries().stream().anyMatch(l -> l.contains("[DEBUG]")),
                    "阈值裁剪不影响内存探针保留 DEBUG");
        } finally {
            Log.closeFileSink();
        }
    }
}
