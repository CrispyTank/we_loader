package com.terraformersmc.modmenu.api;

/**
 * 配置界面工厂（自研兼容门面，独立编写，不复制上游源码）。
 *
 * <p>镜像上游 ModMenu API（分支 1.20.1）{@code com.terraformersmc.modmenu.api.ConfigScreenFactory}：
 * 模组通过 {@link ModMenuApi#getModConfigScreenFactory()} 提供一个工厂，由 ModMenu 在打开
 * 模组配置界面时调用 {@link #create(Object)} 取得配置界面实例。</p>
 *
 * <p>边界口径：上游参数/返回类型为 MC 界面类型
 * {@code net.minecraft.client.gui.screen.Screen}；离线无头环境无该运行时类型，本门面以
 * {@code Object} 占位，仅固定 API 签名位与调用接缝。真实界面创建、渲染与父界面回退绑定
 * MC 运行时，标 {@code BLOCKED-on-real-MC}。</p>
 *
 * @param <T> 配置界面实例类型（上游为 Screen 子类，本层占位为 Object）
 */
@FunctionalInterface
public interface ConfigScreenFactory<T> {

    /**
     * 由父界面构造配置界面。
     *
     * <p>上游签名：{@code S create(Screen parent)}（{@code S extends Screen}）。</p>
     *
     * @param parent 父界面实例（上游 Screen；本层 Object 占位）
     * @return 配置界面实例（上游 Screen；本层 Object 占位；BLOCKED-on-real-MC）
     */
    T create(Object parent);
}
