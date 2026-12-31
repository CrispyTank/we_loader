package net.neoforged.fml.loading;

import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.IModFile;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 模组文件元信息门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.loading.moddiscovery.ModFileInfo}。
 *
 * <p>自研兼容实现：实现 {@link IModFileInfo} 与 {@link IConfigurable}；公开成员签名按
 * 1.20.1 上游源码对齐。底层元数据由内部加载链路填充，取不到时返回安全默认值，
 * 真实签名校验/信任链路 BLOCKED-on-real-MC。</p>
 */
public class ModFileInfo implements IModFileInfo, IConfigurable {

    /** 所属文件（SecureJar 句柄在门面层以 {@link IModFile} 占位）。 */
    private final IModFile modFile;

    /**
     * @param modFile 所属模组文件
     */
    public ModFileInfo(IModFile modFile) {
        this.modFile = modFile;
    }

    @Override
    public List<IModInfo> getMods() {
        return modFile == null ? List.of() : modFile.getModInfos();
    }

    @Override
    public List<LanguageSpec> requiredLanguageLoaders() {
        return List.of();
    }

    @Override
    public boolean showAsResourcePack() {
        return false;
    }

    @Override
    public boolean showAsDataPack() {
        return false;
    }

    @Override
    public Map<String, Object> getFileProperties() {
        return Map.of();
    }

    @Override
    public String getLicense() {
        return "";
    }

    @Override
    public String versionString() {
        return "";
    }

    @Override
    public List<String> usesServices() {
        return List.of();
    }

    @Override
    public IModFile getFile() {
        return modFile;
    }

    @Override
    public IConfigurable getConfig() {
        return this;
    }

    /**
     * @return 问题跟踪 URL；未声明返回 null（上游字段 issueURL）
     */
    public URL getIssueURL() {
        return null;
    }

    /**
     * @return 许可证是否缺失（上游 missingLicense）
     */
    public boolean missingLicense() {
        return true;
    }

    /**
     * @return 代码签名指纹（SHA-256 十六进制串）；无签名返回空，真实验签 BLOCKED-on-real-MC
     */
    public Optional<String> getCodeSigningFingerprint() {
        return Optional.empty();
    }

    /**
     * @return 信任数据描述（签发者/自签名标记）；无签名返回空，待复核
     */
    public Optional<String> getTrustData() {
        return Optional.empty();
    }

    /**
     * @return 模块名（上游取首个模组 id）
     */
    public String moduleName() {
        return getMods().isEmpty() ? "" : getMods().get(0).getModId();
    }

    @Override
    public <T> Optional<T> getConfigElement(String... key) {
        return Optional.empty();
    }

    @Override
    public List<? extends IConfigurable> getConfigList(String... key) {
        return List.of();
    }
}
