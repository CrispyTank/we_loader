package net.neoforged.neoforge.registries;

import io.weloader.exception.DuplicateRegistrationException;
import net.neoforged.bus.api.IEventBus;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 延迟注册器壳。对应上游 {@code DeferredRegister}。
 *
 * <p>B1 纯注册位：在内存中保存 id → 句柄映射；挂接到事件总线与真实 MC 注册表调度
 * 为 B2（BLOCKED-on-real-MC）。重复注册同名条目抛 {@link DuplicateRegistrationException}。</p>
 *
 * @param <T> 注册值类型
 */
public final class DeferredRegister<T> {

    private final String namespace;
    private final String registryName;
    private final Map<ResourceLocation, DeferredHolder<T, ?>> entries = new LinkedHashMap<>();

    private DeferredRegister(String namespace, String registryName) {
        this.namespace = namespace == null || namespace.isBlank() ? "minecraft" : namespace;
        this.registryName = registryName == null ? "" : registryName;
    }

    /**
     * 创建延迟注册器。
     *
     * @param namespace   命名空间
     * @param registryName 注册表名（上游 ResourceKey 名）
     * @param <T>         值类型
     * @return 注册器
     */
    public static <T> DeferredRegister<T> create(String namespace, String registryName) {
        return new DeferredRegister<>(namespace, registryName);
    }

    /**
     * 登记一个条目。
     *
     * @param name     注册路径名
     * @param supplier 值供应商
     * @param <R>      具体值类型
     * @return 注册句柄
     */
    public <R extends T> DeferredHolder<T, R> register(String name, Supplier<? extends R> supplier) {
        ResourceLocation id = new ResourceLocation(namespace, name);
        if (entries.containsKey(id)) {
            throw new DuplicateRegistrationException("注册表重复注册 id: " + id);
        }
        DeferredHolder<T, R> holder = new DeferredHolder<>(id, supplier);
        entries.put(id, holder);
        return holder;
    }

    /**
     * 挂接到模组事件总线（B1 占位：真实 RegisterEvent 调度为 B2）。
     *
     * @param bus 模组私有总线
     */
    public void register(IEventBus bus) {
        // B2 接缝：待真实 MC Registry 的 RegisterEvent 调度接线
    }

    /**
     * @return 已登记条目不可变映射
     */
    public Map<ResourceLocation, DeferredHolder<T, ?>> getEntries() {
        return new LinkedHashMap<>(entries);
    }

    /**
     * @return 注册表名
     */
    public String getRegistryName() {
        return registryName;
    }

    /**
     * @return 真实 MC 注册表（B2 接缝，无头环境返回 null）
     */
    public Object getRegistry() {
        return null;
    }
}
