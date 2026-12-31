package net.neoforged.fml.loading;

import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IModLanguageLoader;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.IModProvider;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 模组文件门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.loading.moddiscovery.ModFile}。
 *
 * <p>自研兼容实现：公开成员签名按 1.20.1 上游源码对齐；SecureJar 句柄、安全状态、
 * 加载器列表等 MC/类加载层对象以 {@code Object} 占位，真实读取链路 BLOCKED-on-real-MC。</p>
 */
public class ModFile implements IModFile {

    private final Type type;

    /**
     * @param type 文件类型
     */
    public ModFile(Type type) {
        this.type = type;
    }

    @Override
    public String getId() {
        return getFileName();
    }

    @Override
    public Object getContents() {
        return null;
    }

    @Override
    public Supplier<Map<String, Object>> getSubstitutionMap() {
        return Map::of;
    }

    @Override
    public Type getType() {
        return type;
    }

    @Override
    public Path getFilePath() {
        return null;
    }

    @Override
    public List<IModInfo> getModInfos() {
        return List.of();
    }

    @Override
    public ModFileScanData getScanResult() {
        return null;
    }

    @Override
    public String getFileName() {
        return "";
    }

    @Override
    public Object getDiscoveryAttributes() {
        return null;
    }

    @Override
    public IModFileInfo getModFileInfo() {
        return null;
    }

    /**
     * @return 底层 SecureJar 句柄（占位，待复核）
     */
    public Object getSecureJar() {
        return null;
    }

    /**
     * @return 访问变换器路径；未声明返回空（上游 getAccessTransformer）
     */
    public Optional<Path> getAccessTransformer() {
        return Optional.empty();
    }

    /**
     * 识别文件内模组。
     *
     * @return 是否识别成功
     */
    public boolean identifyMods() {
        return getType() != Type.MOD;
    }

    /**
     * @return 内嵌核心模组列表（占位）
     */
    public List<IModFile> getCoreMods() {
        return List.of();
    }

    /**
     * 编译类/注解扫描结果。
     *
     * @return 扫描结果（真实扫描器 BLOCKED-on-real-MC）
     */
    public ModFileScanData compileContent() {
        return null;
    }

    /**
     * 扫描文件内类条目。
     *
     * @param pathConsumer 类路径消费者
     */
    public void scanFile(Consumer<Path> pathConsumer) {
        // 真实扫描链路 BLOCKED-on-real-MC
    }

    /**
     * 登记异步扫描句柄。
     *
     * @param future 扫描未来句柄（CompletableFuture 占位）
     */
    public void setFutureScanResult(Object future) {
        // 占位接缝
    }

    /**
     * 回填扫描结果与异常。
     *
     * @param scanData 扫描结果
     * @param throwable 扫描异常，可空
     */
    public void setScanResult(ModFileScanData scanData, Throwable throwable) {
        // 占位接缝
    }

    /**
     * 登记文件级属性。
     *
     * @param fileProperties 属性表
     */
    public void setFileProperties(Map<String, Object> fileProperties) {
        // 占位接缝
    }

    /**
     * @return 语言加载器列表（占位）
     */
    public List<IModLanguageLoader> getLoaders() {
        return List.of();
    }

    /**
     * 在文件内查找资源路径。
     *
     * @param path 资源分段路径
     * @return 资源路径；不存在返回 null
     */
    public Path findResource(String... path) {
        return null;
    }

    /**
     * 识别文件使用的语言适配器。
     */
    public void identifyLanguage() {
        // 真实语言解析链路 BLOCKED-on-real-MC
    }

    /**
     * @return 提供本文件的提供者（占位）
     */
    public IModProvider getProvider() {
        return null;
    }

    /**
     * 设置安全状态句柄。
     *
     * @param status 安全状态（SecureJar.Status 占位）
     */
    public void setSecurityStatus(Object status) {
        // 占位接缝
    }

    /**
     * @return jar 版本（maven ArtifactVersion 占位，待复核）
     */
    public Object getJarVersion() {
        return null;
    }
}
