package io.weloader.core.compat.neoforge;

import io.weloader.core.compat.CompatRegistry;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 各模组私有 FML 总线注册表。
 */
public final class NeoBusRegistry {

    private static final Map<String, NeoBus> BUSES = new LinkedHashMap<>();

    private NeoBusRegistry() {
    }

    /**
     * 取指定模组的总线，不存在则创建。
     *
     * @param modId 模组 id
     * @return 总线
     */
    public static NeoBus busFor(String modId) {
        return BUSES.computeIfAbsent(modId, k -> new NeoBus());
    }

    /**
     * 取当前线程活跃模组的总线。
     *
     * @return 活跃模组总线；无活跃模组时返回一条临时总线（事件不会留存）
     */
    public static NeoBus activeBus() {
        String id = CompatRegistry.activeId();
        if (id == null) {
            return new NeoBus();
        }
        return busFor(id);
    }

    /**
     * 清空全部总线（关闭钩子/测试隔离）。
     */
    public static void clear() {
        BUSES.clear();
    }
}
