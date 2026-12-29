package io.weloader.core.compat.kotlin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Kotlin / kotlinx 模块可见性声明位。
 *
 * <p>区分三类：运行时随加载器打包的模块（stdlib、coroutines-core）、仅构建期 vendor 的
 * 工具链构件（编译器/守护进程/反射/脚本运行时等，不进运行时类路径），以及尚未打包、
 * 预留声明位的其余 kotlinx 模块。第三方模组按需引用未打包模块时，链路应在真实模组解析阶段
 * 给出缺失依赖提示，无头环境不臆造其可用性。</p>
 */
public final class KotlinModuleVisibility {

    /** 运行时已打包（随加载器分发）。 */
    public static final String VISIBILITY_RUNTIME_BUNDLED = "runtime-bundled";

    /** 仅构建期 vendor（不进运行时类路径）。 */
    public static final String VISIBILITY_BUILD_ONLY = "build-only";

    /** 未打包，预留声明位。 */
    public static final String VISIBILITY_RESERVED = "reserved-not-bundled";

    private static final Set<String> RUNTIME_BUNDLED = Set.of(
            "kotlin-stdlib",
            "kotlinx-coroutines-core-jvm"
    );

    private static final Set<String> BUILD_ONLY = Set.of(
            "kotlin-compiler-embeddable",
            "kotlin-daemon-embeddable",
            "kotlin-reflect",
            "kotlin-script-runtime",
            "kotlin-stdlib-annotations",
            "trove4j"
    );

    private static final Set<String> RESERVED = Set.of(
            "kotlinx-serialization-core",
            "kotlinx-serialization-json",
            "kotlinx-atomicfu",
            "kotlinx-collections-immutable",
            "kotlinx-datetime",
            "kotlinx-cli"
    );

    private KotlinModuleVisibility() {
    }

    /**
     * 判定模块可见性分类。
     *
     * @param moduleId 模块 id（artifact 名，忽略大小写与分隔符）
     * @return 可见性分类；未识别返回 {@link #VISIBILITY_RESERVED}
     */
    public static String classify(String moduleId) {
        String key = normalize(moduleId);
        if (RUNTIME_BUNDLED.contains(key)) {
            return VISIBILITY_RUNTIME_BUNDLED;
        }
        if (BUILD_ONLY.contains(key)) {
            return VISIBILITY_BUILD_ONLY;
        }
        return VISIBILITY_RESERVED;
    }
    /**
     * @param moduleId 模块 id
     * @return 是否运行时随加载器打包可见
     */
    public static boolean isRuntimeBundled(String moduleId) {
        return VISIBILITY_RUNTIME_BUNDLED.equals(classify(moduleId));
    }

    /**
     * @return 运行时已打包模块 id 列表
     */
    public static List<String> runtimeBundledModules() {
        return Collections.unmodifiableList(new ArrayList<>(RUNTIME_BUNDLED));
    }

    /**
     * @return 预留未打包模块 id 列表
     */
    public static List<String> reservedModules() {
        return Collections.unmodifiableList(new ArrayList<>(RESERVED));
    }

    private static String normalize(String moduleId) {
        if (moduleId == null) {
            return "";
        }
        return moduleId.trim().toLowerCase(Locale.ROOT)
                .replace('_', '-')
                .replace('.', '-');
    }
}
