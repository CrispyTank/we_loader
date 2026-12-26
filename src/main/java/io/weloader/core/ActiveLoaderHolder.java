package io.weloader.core;

import io.weloader.mod.ModContainer;

import java.util.List;

/**
 * 活跃加载器持有位：供 JVM 层 hook 回调在 MC 主线程读取当前已加载容器，
 * 避免 hook 与模组类加载器互相直接持有。
 *
 * <p>装配 loader 后由 {@code LoaderLauncher} 登记；未登记时读取返回空列表。</p>
 */
public final class ActiveLoaderHolder {

    private static volatile ModLoader activeLoader;

    private ActiveLoaderHolder() {
    }

    /**
     * 登记当前活跃加载器。
     *
     * @param loader 加载器实例
     */
    public static void register(ModLoader loader) {
        activeLoader = loader;
    }

    /**
     * @return 当前活跃加载器；未登记时为 {@code null}
     */
    public static ModLoader getLoader() {
        return activeLoader;
    }

    /**
     * @return 当前已加载容器；未登记或无容器时返回空列表
     */
    public static List<ModContainer> getContainers() {
        ModLoader loader = activeLoader;
        if (loader == null) {
            return List.of();
        }
        return loader.getContainers();
    }
}
