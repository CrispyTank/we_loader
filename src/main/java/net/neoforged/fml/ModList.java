package net.neoforged.fml;

import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.neoforge.NeoModContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 模组列表门面。对应 FML {@code net.neoforged.fml.ModList}。
 *
 * <p>自研兼容实现，容器数据由内部 {@link CompatRegistry} 支撑。</p>
 */
public final class ModList {

    private static final ModList INSTANCE = new ModList();

    private ModList() {
    }

    /**
     * @return 模组列表门面单例
     */
    public static ModList get() {
        return INSTANCE;
    }

    /**
     * 按 id 查询容器。
     *
     * @param modId 模组 id
     * @return 容器门面，不存在返回空
     */
    public Optional<ModContainer> getModContainerById(String modId) {
        return CompatRegistry.byId(modId).map(NeoModContainer::new);
    }

    /**
     * @param modId 模组 id
     * @return 是否已加载
     */
    public boolean isLoaded(String modId) {
        return CompatRegistry.isLoaded(modId);
    }

    /**
     * @return 全部已加载容器门面
     */
    public List<ModContainer> getMods() {
        List<ModContainer> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            result.add(new NeoModContainer(c));
        }
        return result;
    }
}
