package net.neoforged.fml;

import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.neoforge.NeoModContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 模组列表门面。对应 FML {@code net.neoforged.fml.ModList}。
 *
 * <p>自研兼容实现，容器数据由内部 {@link CompatRegistry} 支撑。成员依据 fmlcore-1.20.1
 * javap 事实补齐；模组文件 / 扫描记录类型（{@code IModFileInfo}、{@code ModFileScanData}）
 * 未取得复核，相关访问器以 {@code Object} 占位，标待复核。</p>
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
     * @return 全部已加载容器门面
     */
    public List<ModContainer> getMods() {
        List<ModContainer> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            result.add(new NeoModContainer(c));
        }
        return result;
    }

    /**
     * @param modId 模组 id
     * @return 是否已加载
     */
    public boolean isLoaded(String modId) {
        return CompatRegistry.isLoaded(modId);
    }

    /**
     * @return 已加载模组数量
     */
    public int size() {
        return CompatRegistry.all().size();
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
     * 按 id 查询模组主类实例。
     *
     * @param modId 模组 id
     * @return 模组实例，不存在返回空
     */
    public Optional<Object> getModObjectById(String modId) {
        return CompatRegistry.byId(modId).map(io.weloader.mod.ModContainer::getInstance);
    }

    /**
     * 按模组主类实例反查容器。
     *
     * @param mod 模组实例
     * @return 匹配容器，不存在返回空
     */
    public Optional<ModContainer> getModContainerByObject(Object mod) {
        if (mod == null) {
            return Optional.empty();
        }
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            if (mod.equals(c.getInstance())) {
                return Optional.of(new NeoModContainer(c));
            }
        }
        return Optional.empty();
    }

    /**
     * @return 模组文件信息列表（类型 {@code IModFileInfo} 待复核，占位 Object）
     */
    public List<Object> getModFiles() {
        return new ArrayList<>();
    }

    /**
     * 按 id 查询模组文件信息（类型待复核，占位 Object）。
     *
     * @param modId 模组 id
     * @return 文件信息，不存在返回空
     */
    public Optional<Object> getModFileById(String modId) {
        return Optional.empty();
    }

    /**
     * @return 全部扫描数据（类型 {@code ModFileScanData} 待复核，占位 Object）
     */
    public List<Object> getAllScanData() {
        return new ArrayList<>();
    }
}
