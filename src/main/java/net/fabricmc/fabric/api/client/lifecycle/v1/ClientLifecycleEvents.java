package net.fabricmc.fabric.api.client.lifecycle.v1;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 客户端生命周期事件兼容门面。对应 Fabric API
 * {@code net.fabricmc.fabric.api.client.lifecycle.v1.ClientLifecycleEvents}。
 *
 * <p>自研兼容实现：当前仅挂接 {@link #CLIENT_STARTED} 一条最常用链路，
 * 由加载器在 READY 阶段统一派发；其余 Fabric API 事件（方块/物品/渲染/网络等）
 * 未在本轮覆盖，见支持矩阵缺口清单。</p>
 */
public final class ClientLifecycleEvents {

    private ClientLifecycleEvents() {
    }

    /**
     * 事件订阅位门面。
     *
     * @param <T> 监听类型
     */
    public interface Event<T> {

        /**
         * 注册监听。
         *
         * @param listener 监听实例
         */
        void register(T listener);
    }

    /**
     * 客户端启动完成监听接口。
     */
    public interface ClientStarted {

        /**
         * 客户端启动完成回调。
         */
        void onClientStarted();
    }

    private static final List<ClientStarted> CLIENT_STARTED_LISTENERS = new CopyOnWriteArrayList<>();

    /** 客户端启动完成事件订阅位。 */
    public static final Event<ClientStarted> CLIENT_STARTED = new Event<ClientStarted>() {
        @Override
        public void register(ClientStarted listener) {
            if (listener != null) {
                CLIENT_STARTED_LISTENERS.add(listener);
            }
        }
    };

    /**
     * 派发客户端启动完成事件（加载器 READY 阶段调用，不在模组代码内调用）。
     */
    public static void fireClientStarted() {
        for (ClientStarted listener : CLIENT_STARTED_LISTENERS) {
            try {
                listener.onClientStarted();
            } catch (Throwable t) {
                io.weloader.util.Log.error("Fabric 生命周期监听执行失败，已隔离: " + t.getMessage());
            }
        }
    }

    /**
     * 关闭钩子清空监听。
     */
    public static void clear() {
        CLIENT_STARTED_LISTENERS.clear();
    }
}
