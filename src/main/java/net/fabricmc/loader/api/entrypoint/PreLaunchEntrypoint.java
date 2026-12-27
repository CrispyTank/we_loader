package net.fabricmc.loader.api.entrypoint;

/**
 * 加载早期 PreLaunch 阶段入口点。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint}。
 *
 * <p>上游 key 为 {@code preLaunch}；自研兼容层当前在加载早期阶段不单独派发，
 * 接口与回调签名保留，调度接线待真实加载链路复核。</p>
 */
@FunctionalInterface
public interface PreLaunchEntrypoint {

    /**
     * PreLaunch 阶段回调。
     */
    void onPreLaunch();
}
