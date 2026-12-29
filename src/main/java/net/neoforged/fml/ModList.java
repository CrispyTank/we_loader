package net.neoforged.fml;

import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.neoforge.NeoModContainer;
import io.weloader.core.compat.neoforge.NeoModInfo;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.IModFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * 模组列表门面。对应上游 {@code net.neoforged.fml.ModList}。
 *
 * <p>自研兼容实现：容器数据由内部 {@link CompatRegistry} 支撑；文件信息 / 扫描记录在真实
 * 类扫描链路接入前为空（BLOCKED-on-real-MC）。</p>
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
     * @return 全部已加载模组信息
     */
    public List<IModInfo> getMods() {
        List<IModInfo> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            result.add(new NeoModInfo(c.getMetadata()));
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
    public Optional<? extends ModContainer> getModContainerById(String modId) {
        return CompatRegistry.byId(modId).map(NeoModContainer::new);
    }

    /**
     * @return 模组文件信息列表（真实文件发现链路接入前为空）
     */
    public List<IModFileInfo> getModFiles() {
        return new ArrayList<>();
    }

    /**
     * 按 id 查询模组文件信息。
     *
     * @param modId 模组 id
     * @return 文件信息，不存在返回 null
     */
    public IModFileInfo getModFileById(String modId) {
        return null;
    }

    /**
     * @return 全部类扫描数据（真实类扫描链路接入前为空）
     */
    public List<ModFileScanData> getAllScanData() {
        return new ArrayList<>();
    }

    /**
     * 遍历模组文件。
     *
     * @param fileConsumer 文件消费者
     */
    public void forEachModFile(Consumer<IModFile> fileConsumer) {
        // 真实文件发现链路 BLOCKED-on-real-MC
    }

    /**
     * 按函数映射模组文件。
     *
     * @param function 映射函数
     * @param <T>      结果类型
     * @return 映射结果流
     */
    public <T> Stream<T> applyForEachModFile(Function<IModFile, T> function) {
        return Stream.empty();
    }

    /**
     * 遍历模组容器。
     *
     * @param consumer 消费入参：模组 id 与容器
     */
    public void forEachModContainer(BiConsumer<String, ModContainer> consumer) {
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            consumer.accept(c.getMetadata().getId(), new NeoModContainer(c));
        }
    }

    /**
     * @return 排序后的容器列表（当前按登记顺序，排序规则待真实链路复核）
     */
    public List<ModContainer> getSortedMods() {
        List<ModContainer> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.all()) {
            result.add(new NeoModContainer(c));
        }
        return result;
    }

    /**
     * 按顺序遍历容器。
     *
     * @param consumer 容器消费者
     */
    public void forEachModInOrder(Consumer<ModContainer> consumer) {
        getSortedMods().forEach(consumer);
    }

    /**
     * 按函数映射容器。
     *
     * @param function 映射函数
     * @param <T>      结果类型
     * @return 映射结果流
     */
    public <T> Stream<T> applyForEachModContainer(Function<ModContainer, T> function) {
        return getSortedMods().stream().map(function);
    }

    // ---- 遗留别名（旧 1.20.1 包装层使用，fml-main 上游无对应方法） ----

    /**
     * 按 id 查询模组主类实例（遗留）。
     *
     * @param modId 模组 id
     * @return 模组实例，不存在返回空
     */
    public Optional<Object> getModObjectById(String modId) {
        return CompatRegistry.byId(modId).map(io.weloader.mod.ModContainer::getInstance);
    }

    /**
     * 按模组主类实例反查容器（遗留）。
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
}
