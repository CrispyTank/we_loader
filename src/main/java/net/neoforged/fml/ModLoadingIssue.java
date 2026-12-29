package net.neoforged.fml;

import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.IModFile;

import java.nio.file.Path;
import java.util.List;

/**
 * 加载问题记录门面。对应上游 {@code net.neoforged.fml.ModLoadingIssue}。
 *
 * <p>自研兼容实现：记录字段按上游对齐；真实问题采集链路待真实加载流程接入
 * （BLOCKED-on-real-MC）。</p>
 */
public record ModLoadingIssue(
        Severity severity,
        String translationKey,
        List<Object> translationArgs,
        Throwable cause,
        Path affectedPath,
        IModFile affectedModFile,
        IModInfo affectedMod) {

    /** 问题严重级别。 */
    public enum Severity {
        /** 告警，不阻断加载。 */
        WARNING,
        /** 错误，阻断加载。 */
        ERROR
    }

    /**
     * 构造错误问题。
     *
     * @param translationKey 翻译键
     * @param args            翻译参数
     * @return 错误问题记录
     */
    public static ModLoadingIssue error(String translationKey, Object... args) {
        return new ModLoadingIssue(Severity.ERROR, translationKey, List.of(args), null, null, null, null);
    }

    /**
     * 构造告警问题。
     *
     * @param translationKey 翻译键
     * @param args            翻译参数
     * @return 告警问题记录
     */
    public static ModLoadingIssue warning(String translationKey, Object... args) {
        return new ModLoadingIssue(Severity.WARNING, translationKey, List.of(args), null, null, null, null);
    }

    /**
     * 附带受影响路径。
     *
     * @param path 受影响路径
     * @return 新记录
     */
    public ModLoadingIssue withAffectedPath(Path path) {
        return new ModLoadingIssue(severity, translationKey, translationArgs, cause, path, affectedModFile, affectedMod);
    }

    /**
     * 附带原始原因。
     *
     * @param throwable 原始原因
     * @return 新记录
     */
    public ModLoadingIssue withCause(Throwable throwable) {
        return new ModLoadingIssue(severity, translationKey, translationArgs, throwable, affectedPath, affectedModFile, affectedMod);
    }

    /**
     * 覆盖严重级别。
     *
     * @param level 严重级别
     * @return 新记录
     */
    public ModLoadingIssue withSeverity(Severity level) {
        return new ModLoadingIssue(level, translationKey, translationArgs, cause, affectedPath, affectedModFile, affectedMod);
    }
}
