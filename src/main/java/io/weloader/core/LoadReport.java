package io.weloader.core;

import io.weloader.mod.ModContainer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 加载结构化结果：已加载模组、跳过模组及原因、错误计数均可观测。
 *
 * <p>默认策略下坏模组被收集为跳过记录并继续加载其余模组；严格模式下首个失败即中断。
 * 本对象只记录加载结果，不扩大加载器的信任边界（模组代码仍具 JVM 同等权限）。</p>
 */
public final class LoadReport {

    /** 失败归类（结构化隔离原因）。 */
    public enum FailureKind {
        /** 元数据解析失败（JSON/TOML 非法、缺必填字段）。 */
        PARSE,
        /** 依赖图解析/环检测失败。 */
        RESOLVE,
        /** 必需依赖在环境中缺失。 */
        MISSING_DEP,
        /** 入口/实例化期解析不到 MC 或依赖类（intermediary 名、缺 Fabric API 等）。 */
        MISSING_CLASS,
        /** 门面/API 未覆盖，接口或钩子不可用。 */
        FACADE,
        /** 运行期回调/生命周期异常。 */
        RUNTIME,
        /** 其余未归类异常。 */
        OTHER
    }

    /** 单条跳过/失败记录。 */
    public static final class SkipRecord {
        private final String sourceName;
        private final String modId;
        private final String stage;
        private final String reason;
        private final Throwable cause;
        private final FailureKind kind;
        private final String missingClass;
        private final String missingDepId;
        private final String attemptedObf;
        private final String namedName;

        private SkipRecord(String sourceName, String modId, String stage, String reason,
                           Throwable cause, FailureKind kind, String missingClass, String missingDepId,
                           String attemptedObf, String namedName) {
            this.sourceName = sourceName;
            this.modId = modId;
            this.stage = stage;
            this.reason = reason;
            this.cause = cause;
            this.kind = kind;
            this.missingClass = missingClass;
            this.missingDepId = missingDepId;
            this.attemptedObf = attemptedObf;
            this.namedName = namedName;
        }

        /** @return 来源 jar / 目录名 */
        public String getSourceName() {
            return sourceName;
        }

        /** @return 模组 id（解析失败时可能为 null） */
        public String getModId() {
            return modId;
        }

        /** @return 失败所处阶段：DISCOVER / RESOLVE / LOAD / LIFECYCLE */
        public String getStage() {
            return stage;
        }

        /** @return 可读失败原因 */
        public String getReason() {
            return reason;
        }

        /** @return 原始异常（可能为 null） */
        public Throwable getCause() {
            return cause;
        }

        /** @return 失败归类 */
        public FailureKind getKind() {
            return kind;
        }

        /** @return 解析不到的类名（intermediary/混淆名，无则 null） */
        public String getMissingClass() {
            return missingClass;
        }

        /** @return 缺失的依赖模组 id（无则 null） */
        public String getMissingDepId() {
            return missingDepId;
        }

        /** @return 链接缺失时已尝试的 obf 内部名（映射可查时；无则 null） */
        public String getAttemptedObf() {
            return attemptedObf;
        }

        /** @return 链接缺失时可拿到的 named FQN（映射可查时；无则 null） */
        public String getNamedName() {
            return namedName;
        }
    }

    private final boolean strictMode;
    private final List<ModContainer> loaded = new ArrayList<>();
    private final List<SkipRecord> skipped = new ArrayList<>();

    /**
     * @param strictMode 严格模式：首个失败即中断
     */
    public LoadReport(boolean strictMode) {
        this.strictMode = strictMode;
    }

    /**
     * 记录一个成功加载的模组。
     *
     * @param container 模组容器
     */
    public void addLoaded(ModContainer container) {
        loaded.add(container);
    }

    /**
     * 记录一条跳过/失败记录（归类为 OTHER，无结构化附加项）。
     *
     * @param sourceName 来源 jar / 目录名
     * @param modId      模组 id（可空）
     * @param stage      失败阶段
     * @param reason     可读原因
     * @param cause      原始异常（可空）
     */
    public void addSkip(String sourceName, String modId, String stage, String reason, Throwable cause) {
        addSkip(sourceName, modId, stage, reason, cause, FailureKind.OTHER, null, null);
    }

    /**
     * 记录一条结构化跳过/失败记录。
     *
     * @param sourceName  来源 jar / 目录名
     * @param modId       模组 id（可空）
     * @param stage       失败阶段
     * @param reason      可读原因
     * @param cause       原始异常（可空）
     * @param kind        失败归类
     * @param missingClass 解析不到的类名（可空）
     * @param missingDepId 缺失依赖 id（可空）
     */
    public void addSkip(String sourceName, String modId, String stage, String reason, Throwable cause,
                        FailureKind kind, String missingClass, String missingDepId) {
        addSkip(sourceName, modId, stage, reason, cause, kind, missingClass, missingDepId, null, null);
    }

    /**
     * 记录一条结构化跳过/失败记录（含链接缺失符号三向信息）。
     *
     * @param sourceName  来源 jar / 目录名
     * @param modId       模组 id（可空）
     * @param stage       失败阶段
     * @param reason      可读原因
     * @param cause       原始异常（可空）
     * @param kind        失败归类
     * @param missingClass 解析不到的类名（可空）
     * @param missingDepId 缺失依赖 id（可空）
     * @param attemptedObf 已尝试的 obf 内部名（可空）
     * @param namedName    可拿到的 named FQN（可空）
     */
    public void addSkip(String sourceName, String modId, String stage, String reason, Throwable cause,
                        FailureKind kind, String missingClass, String missingDepId,
                        String attemptedObf, String namedName) {
        skipped.add(new SkipRecord(sourceName, modId, stage, reason, cause,
                kind, missingClass, missingDepId, attemptedObf, namedName));
    }

    /** @return 成功加载的模组容器（不可变视图） */
    public List<ModContainer> getLoaded() {
        return Collections.unmodifiableList(loaded);
    }

    /** @return 跳过/失败记录（不可变视图） */
    public List<SkipRecord> getSkipped() {
        return Collections.unmodifiableList(skipped);
    }

    /** @return 成功加载模组数 */
    public int getLoadedCount() {
        return loaded.size();
    }

    /** @return 跳过/失败模组数 */
    public int getSkippedCount() {
        return skipped.size();
    }

    /** @return 错误计数（跳过/失败记录数） */
    public int getErrorCount() {
        return skipped.size();
    }

    /** @return 是否严格模式 */
    public boolean isStrictMode() {
        return strictMode;
    }
}
