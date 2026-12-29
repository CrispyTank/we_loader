package net.neoforged.neoforgespi.language;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingException;
import net.neoforged.neoforgespi.locating.IModFile;

import java.util.Collection;

/**
 * 模组语言适配器门面。对应上游
 * {@code net.neoforged.neoforgespi.language.IModLanguageLoader}。
 *
 * <p>自研兼容实现：经 ServiceLoader 发现；真实容器构造绑定 MC 类加载层，
 * BLOCKED-on-real-MC。</p>
 */
public interface IModLanguageLoader {

    /**
     * @return 语言适配器名
     */
    String name();

    /**
     * @return 适配器版本
     */
    String version();

    /**
     * 加载并构造模组容器。
     *
     * @param info               模组信息
     * @param modFileScanResults 类扫描结果
     * @param layer              模组模块层
     * @return 构造的容器
     * @throws ModLoadingException 加载失败
     */
    ModContainer loadMod(IModInfo info, ModFileScanData modFileScanResults, ModuleLayer layer)
            throws ModLoadingException;

    /**
     * 校验模组文件并上报问题。
     *
     * @param file             模组文件
     * @param loadedContainers 已由本适配器构造的容器
     * @param reporter         问题上报接口（占位）
     */
    default void validate(IModFile file, Collection<ModContainer> loadedContainers, Object reporter) {
        // 默认无校验动作
    }
}
