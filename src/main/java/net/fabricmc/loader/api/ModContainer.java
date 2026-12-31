package net.fabricmc.loader.api;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.metadata.ModMetadata;

/**
 * 模组容器兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.ModContainer}。
 *
 * <p>自研兼容实现，内部包装加载器 {@link io.weloader.mod.ModContainer}。</p>
 */
public interface ModContainer {

    /**
     * @return 模组元数据门面
     */
    ModMetadata getMetadata();

    /**
     * @return 模组根路径列表（JAR/文件夹；虚拟 FileSystem 路径场景待真实链路验证）
     */
    List<Path> getRootPaths();

    /**
     * 在根路径内按 {@code /} 分隔定位已存在文件。
     *
     * @param file 相对路径
     * @return 定位到的路径；不存在返回空
     */
    Optional<Path> findPath(String file);

    /**
     * @return 模组加载来源
     */
    ModOrigin getOrigin();

    /**
     * @return 嵌套 JAR 的父模组；非嵌套返回空
     */
    Optional<ModContainer> getContainingMod();

    /**
     * @return 本模组内嵌的活跃子模组
     */
    Collection<ModContainer> getContainedMods();

    // ---- 上游 0.16.14 弃用兼容方法（默认委托到新方法）----

    /**
     * @return 首个根路径
     * @deprecated 上游已弃用，保留兼容；新代码用 {@link #getRootPaths()}
     */
    @Deprecated
    default Path getRoot() {
        return getRootPath();
    }

    /**
     * @return 首个根路径
     * @deprecated 上游已弃用，保留兼容；新代码用 {@link #getRootPaths()}
     */
    @Deprecated
    default Path getRootPath() {
        List<Path> roots = getRootPaths();
        return roots.isEmpty() ? null : roots.get(0);
    }

    /**
     * 在根路径内定位文件。
     *
     * @param file 相对路径
     * @return 定位到的路径；不存在返回 null
     * @deprecated 上游已弃用，保留兼容；新代码用 {@link #findPath(String)}
     */
    @Deprecated
    default Path getPath(String file) {
        return findPath(file).orElse(null);
    }
}
