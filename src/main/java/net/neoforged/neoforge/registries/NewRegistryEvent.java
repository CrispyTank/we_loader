package net.neoforged.neoforge.registries;

import java.util.ArrayList;
import java.util.List;

/**
 * 新注册表创建事件壳。对应上游 {@code NewRegistryEvent}。
 *
 * <p>B1 纯事件壳：记录待创建的注册表构建器与已登记注册表；真实创建 MC Registry 为 B2。</p>
 */
public final class NewRegistryEvent {

    private final List<RegistryBuilder> builders = new ArrayList<>();
    private final List<Object> registries = new ArrayList<>();

    /**
     * 登记一个注册表构建器。
     *
     * @param builder 注册表构建器
     */
    public void create(RegistryBuilder builder) {
        if (builder != null) {
            builders.add(builder);
        }
    }

    /**
     * 登记已构造的注册表。
     *
     * @param registry 注册表实例（MC 类型，B2）
     */
    public void register(Object registry) {
        if (registry != null) {
            registries.add(registry);
        }
    }

    /**
     * @return 已登记构建器
     */
    public List<RegistryBuilder> getBuilders() {
        return new ArrayList<>(builders);
    }

    /**
     * @return 已登记注册表
     */
    public List<Object> getRegistries() {
        return new ArrayList<>(registries);
    }
}
