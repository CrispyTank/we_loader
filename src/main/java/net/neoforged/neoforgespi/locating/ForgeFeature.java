package net.neoforged.neoforgespi.locating;

import net.neoforged.neoforgespi.language.IModInfo;

/**
 * 特性门面。对应上游 {@code net.neoforged.neoforgespi.locating.ForgeFeature}。
 *
 * <p>自研兼容实现：仅建模 mods.toml 声明的特性绑定记录 {@link Bound}；特性注册表与
 * 判定链路（{@code IFeatureTest}）未在本地建模，待复核（BLOCKED-on-real-MC）。</p>
 */
public final class ForgeFeature {

    private ForgeFeature() {
    }

    /**
     * 模组声明的特性绑定。
     *
     * @param featureName  特性名
     * @param featureBound 请求的绑定值串
     * @param modInfo      所属模组信息
     */
    public record Bound(String featureName, String featureBound, IModInfo modInfo) {
    }
}
