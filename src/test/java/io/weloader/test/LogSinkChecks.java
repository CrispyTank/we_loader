package io.weloader.test;

import io.weloader.bootstrap.ArgsParser;
import io.weloader.core.compat.CompatRegistry;
import io.weloader.util.Log;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 日志分级与启动日志文件落盘离线校验：四级落文件、游戏目录解析（JVM 属性优先 / agent-arg
 * 补充 / 回退 user.dir）、接收器重接换目录、写失败降级留痕、阈值裁剪、版本解析链路、
 * {@code CompatRegistry.setPaths} 重接日志。真实 MC 真机行为仍 BLOCKED-on-real-MC。
 */
public final class LogSinkChecks {

    private LogSinkChecks() {
    }

    public static void run() throws Exception {
        checkLevelsWrittenToFile();
        checkGameDirResolution();
        checkReinitSwitchDir();
        checkWriteFailureFallback();
        checkThresholdFilter();
        checkVersionResolution();
        checkCompatRegistryReconnect();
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
        String savedWeloader = System.getProperty("weloader.gameDir");
        String savedGameDirProp = System.getProperty("gameDir");
        Path explicit = Files.createTempDirectory("log-sink-prop");
        Path agentArg = Files.createTempDirectory("log-sink-agentarg");
        try {
            System.clearProperty("weloader.gameDir");
            System.clearProperty("gameDir");
            System.clearProperty("minecraft.gameDirectory");
            System.clearProperty("minecraft.gameDir");

            // 1) JVM 系统属性优先
            System.setProperty("weloader.gameDir", explicit.toString());
            TestSuite.recordCheck(explicit.equals(Log.resolveGameDir()),
                    "游戏目录优先解析 JVM 属性 weloader.gameDir");

            // 2) 无 JVM 属性时，agent-arg --gameDir 经覆盖接缝补充命中
            System.clearProperty("weloader.gameDir");
            ArgsParser parsed = ArgsParser.parse(new String[]{"--gameDir", agentArg.toString()});
            TestSuite.recordCheck(agentArg.equals(parsed.getGameDir()),
                    "--gameDir 空格形式解析出游戏目录");
            Log.setGameDirOverride(parsed.getGameDir());
            TestSuite.recordCheck(agentArg.equals(Log.resolveGameDir()),
                    "agent-arg --gameDir 经覆盖接缝命中 resolveGameDir");

            // 等号形式与 --game-dir 等价别名
            ArgsParser parsedEq = ArgsParser.parse(new String[]{"--gameDir=" + agentArg});
            TestSuite.recordCheck(agentArg.equals(parsedEq.getGameDir()),
                    "--gameDir=<dir> 等号形式解析命中");
            ArgsParser parsedDash = ArgsParser.parse(new String[]{"--game-dir", agentArg.toString()});
            TestSuite.recordCheck(agentArg.equals(parsedDash.getGameDir()),
                    "--game-dir 等价别名解析命中");
            ArgsParser parsedDashEq = ArgsParser.parse(new String[]{"--game-dir=" + agentArg});
            TestSuite.recordCheck(agentArg.equals(parsedDashEq.getGameDir()),
                    "--game-dir=<dir> 等号形式解析命中");

            // 3) 未命中回退 user.dir
            Log.setGameDirOverride(null);
            Path fallback = Log.resolveGameDir();
            TestSuite.recordCheck(fallback != null && !fallback.toString().isBlank(),
                    "无属性/无 agent-arg 时回退 user.dir 解析到游戏目录");
        } finally {
            Log.setGameDirOverride(null);
            if (savedWeloader != null) {
                System.setProperty("weloader.gameDir", savedWeloader);
            } else {
                System.clearProperty("weloader.gameDir");
            }
            if (savedGameDirProp != null) {
                System.setProperty("gameDir", savedGameDirProp);
            } else {
                System.clearProperty("gameDir");
            }
        }
    }

    private static void checkReinitSwitchDir() throws Exception {
        Path dirA = Files.createTempDirectory("log-sink-reinit-a");
        Path dirB = Files.createTempDirectory("log-sink-reinit-b");
        try {
            Log.clear();
            Log.initFileSink(dirA, "reinit-ver");
            Log.info("切换前旧目录条目");
            Log.closeFileSink();

            Path oldFile = dirA.resolve("logs/we-loader-reinit-ver.log");
            TestSuite.recordCheck(Files.exists(oldFile), "重接前日志写入旧目录文件");

            int before = Log.getEntries().size();
            // gameDir 传真实目录、version 传 null：保留既有版本，重指到新目录
            Log.reinitFileSink(dirB, null);
            Log.info("切换后新目录条目");
            Log.closeFileSink();

            Path newFile = dirB.resolve("logs/we-loader-reinit-ver.log");
            TestSuite.recordCheck(Files.exists(newFile), "重接后日志写入新目录文件");
            List<String> newLines = Files.readAllLines(newFile, StandardCharsets.UTF_8);
            TestSuite.recordCheck(newLines.stream().anyMatch(l -> l.contains("切换后新目录条目")),
                    "新目录文件含切换后条目");
            List<String> oldLines = Files.readAllLines(oldFile, StandardCharsets.UTF_8);
            TestSuite.recordCheck(oldLines.stream().noneMatch(l -> l.contains("切换后新目录条目")),
                    "旧目录文件不含切换后条目");

            // 内存探针不丢：切换前后条目都在
            TestSuite.recordCheck(Log.getEntries().size() >= before + 1,
                    "重接未丢失此前内存探针条目");
            TestSuite.recordCheck(Log.getEntries().stream().anyMatch(l -> l.contains("切换前旧目录条目")),
                    "切换前条目仍在内存探针");
        } finally {
            Log.closeFileSink();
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

    private static void checkVersionResolution() {
        // 纯链路：Manifest 优先于属性，属性优先于内置默认；空白值按缺失处理。
        TestSuite.recordCheck("1.2.3".equals(Log.chainVersion("1.2.3", "prop-ver")),
                "Manifest Implementation-Version 优先于 weloader.version 属性");
        TestSuite.recordCheck("prop-ver".equals(Log.chainVersion(null, "prop-ver")),
                "Manifest 缺失回退 weloader.version 属性");
        TestSuite.recordCheck(Log.DEFAULT_BUILD_VERSION.equals(Log.chainVersion(null, null)),
                "Manifest/属性均缺失回退内置默认版本常量");
        TestSuite.recordCheck(Log.DEFAULT_BUILD_VERSION.equals(Log.chainVersion("  ", null)),
                "空白 Manifest 版本按缺失处理");
        TestSuite.recordCheck("1.2.3".equals(Log.chainVersion("  1.2.3  ", null)),
                "Manifest 版本串去空白后命中");
        // 真实链路在 classes 目录（无 jar Manifest）场景下不得抛异常，且返回非空版本串。
        String resolved = Log.resolveVersion();
        TestSuite.recordCheck(resolved != null && !resolved.isBlank(),
                "resolveVersion 真实链路返回非空版本串");
    }

    private static void checkCompatRegistryReconnect() throws Exception {
        Path dir = Files.createTempDirectory("log-sink-compat");
        Path other = Files.createTempDirectory("log-sink-compat-other");
        try {
            Log.clear();
            // 先把接收器挂到别的目录，模拟 bootstrap 早期 gameDir 未定的状态。
            Log.initFileSink(other, "compat-ver");
            CompatRegistry.setPaths(dir, dir.resolve("config"));
            Log.info("装配阶段重接条目");
            Log.closeFileSink();

            Path file = dir.resolve("logs/we-loader-compat-ver.log");
            TestSuite.recordCheck(Files.exists(file),
                    "setPaths 后日志接收器重指到真实游戏目录");
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            TestSuite.recordCheck(lines.stream().anyMatch(l -> l.contains("装配阶段重接条目")),
                    "重接后条目落入真实游戏目录文件");
        } finally {
            CompatRegistry.clear();
            Log.closeFileSink();
        }
    }
}
