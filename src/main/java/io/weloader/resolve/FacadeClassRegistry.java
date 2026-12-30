package io.weloader.resolve;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 提供面门面类前缀登记表：把我方自研门面包（签名层接缝）与 MC / 第三方运行时类区分开。
 *
 * <p>口径边界：</p>
 * <ul>
 *   <li>登记表只收录我方源码树中确实存在对应门面包的前缀；第三方模组自身类（如
 *       {@code net.irisshaders.*}）与 MC 类（{@code net.minecraft.**}）不在此列；</li>
 *   <li>缺失类落在某一门面前缀内时，归为 {@link io.weloader.core.LoadReport.FailureKind#FACADE}
 *       （API 签名位未覆盖 / 运行时门面未落地），与真正的 MC / 第三方类缺失区分；</li>
 *   <li>门面是 API 签名层，不代表上游模块完整运行时已落地。</li>
 * </ul>
 */
public final class FacadeClassRegistry {

    /** 已提供门面包前缀（内部名，斜杠分隔，含尾部斜杠）。 */
    private static final List<String> FACADE_PREFIXES;

    static {
        List<String> prefixes = new ArrayList<>();
        prefixes.add("com/terraformersmc/modmenu/api/");
        prefixes.add("net/fabricmc/fabric/api/");
        prefixes.add("net/fabricmc/loader/api/");
        prefixes.add("net/neoforged/fml/");
        prefixes.add("net/neoforged/bus/api/");
        prefixes.add("net/neoforged/api/");
        prefixes.add("net/neoforged/neoforge/");
        prefixes.add("net/neoforged/neoforgespi/");
        FACADE_PREFIXES = Collections.unmodifiableList(prefixes);
    }

    private FacadeClassRegistry() {
    }

    /**
     * 判断给定类二进制名是否属于我方提供面门面包。
     *
     * @param binaryName 类二进制名（斜杠或点分隔，可空）
     * @return 属于已登记门面包返回 true
     */
    public static boolean isProvidedFacadeClass(String binaryName) {
        if (binaryName == null || binaryName.isBlank()) {
            return false;
        }
        String normalized = binaryName.trim().replace('.', '/').toLowerCase(Locale.ROOT);
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        for (String prefix : FACADE_PREFIXES) {
            if (normalized.startsWith("/" + prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return 已登记门面包前缀（不可变视图）
     */
    public static List<String> facadePrefixes() {
        return FACADE_PREFIXES;
    }
}
