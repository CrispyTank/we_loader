package net.neoforged.neoforgespi.language;

import net.neoforged.neoforgespi.locating.IModFile;

import java.util.List;
import java.util.Map;

/**
 * 模组文件元信息门面。对应上游 {@code net.neoforged.neoforgespi.language.IModFileInfo}。
 *
 * <p>自研兼容实现：版本区间类型（maven {@code VersionRange}）未在本地建模，
 * {@link LanguageSpec#acceptedVersions()} 以 {@code Object} 占位，待复核。</p>
 */
public interface IModFileInfo {

    /**
     * 语言加载器规格记录。
     *
     * @param languageName 语言加载器名
     * @param acceptedVersions 接受的版本区间（maven VersionRange 占位）
     */
    record LanguageSpec(String languageName, Object acceptedVersions) {
    }

    /**
     * @return 文件内全部模组信息
     */
    List<IModInfo> getMods();

    /**
     * @return 所需语言加载器规格
     */
    List<LanguageSpec> requiredLanguageLoaders();

    /**
     * @return 是否作为资源包展示
     */
    boolean showAsResourcePack();

    /**
     * @return 是否作为数据包展示
     */
    boolean showAsDataPack();

    /**
     * @return 文件级自定义属性表
     */
    Map<String, Object> getFileProperties();

    /**
     * @return 许可证标识
     */
    String getLicense();

    /**
     * @return 版本字符串
     */
    String versionString();

    /**
     * @return 声明使用的服务名列表
     */
    List<String> usesServices();

    /**
     * @return 底层模组文件
     */
    IModFile getFile();

    /**
     * @return 文件配置节点
     */
    IConfigurable getConfig();
}
