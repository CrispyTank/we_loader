package net.neoforged.neoforgespi.locating;

import java.util.List;

/**
 * 依赖定位器门面。对应上游 1.20.1 {@code net.minecraftforge.forgespi.locating.IDependencyLocator}。
 *
 * <p>自研兼容实现：SPI 接口源码位于外部 FML/forgespi 制品；成员由 1.20.1 实现类
 * （{@code AbstractJarFileDependencyLocator}/{@code JarInJarDependencyLocator}）反推。
 * 扫描入参在 1.20.1 为 {@code Iterable<IModFile>}。</p>
 */
public interface IDependencyLocator extends IModLocator {

    /**
     * 在已定位模组基础上扫描附加依赖。
     *
     * @param loadedMods 已定位的模组文件
     * @return 发现的依赖文件列表
     */
    List<IModFile> scanMods(Iterable<IModFile> loadedMods);
}
