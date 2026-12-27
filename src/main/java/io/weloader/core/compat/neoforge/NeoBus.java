package io.weloader.core.compat.neoforge;

import io.weloader.api.event.CancelableEvent;
import net.neoforged.bus.api.IEventListener;
import net.neoforged.bus.api.IEventBus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单模组 FML 事件总线实现。按事件类型保存监听，派发时精确匹配类型；
 * 可取消事件委托 WE 核心 {@link CancelableEvent} 语义，派发后回传取消状态。
 */
public final class NeoBus implements IEventBus {

    private final Map<Class<?>, List<IEventListener<Object>>> listeners = new LinkedHashMap<>();

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void addListener(Class<T> type, IEventListener<T> listener) {
        if (type == null || listener == null) {
            return;
        }
        listeners.computeIfAbsent(type, k -> new ArrayList<>())
                .add((IEventListener<Object>) listener);
    }

    @Override
    public boolean post(Object event) {
        if (event == null) {
            return true;
        }
        List<IEventListener<Object>> list = listeners.get(event.getClass());
        if (list != null) {
            for (IEventListener<Object> listener : list) {
                try {
                    listener.invoke(event);
                } catch (Throwable t) {
                    io.weloader.util.Log.error("NeoForge 总线监听执行失败，已隔离: " + t.getMessage());
                }
            }
        }
        if (event instanceof CancelableEvent cancelable) {
            return !cancelable.isCanceled();
        }
        return true;
    }

    /**
     * @return 当前总线注册的监听数（探针用）
     */
    public int listenerCount() {
        int total = 0;
        for (List<IEventListener<Object>> l : listeners.values()) {
            total += l.size();
        }
        return total;
    }
}
