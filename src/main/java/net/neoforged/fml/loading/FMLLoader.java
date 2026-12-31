package net.neoforged.fml.loading;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.ModFile;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * FML 加载器门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.loading.FMLLoader}。
 *
 * <p>自研兼容实现：公开静态成员签名按 1.20.1 上游源码对齐。modlauncher 环境、
 * 启动处理器、核心模组提供者、版本信息等 MC/启动层对象以 {@code Object} 占位，
 * 真实接线 BLOCKED-on-real-MC；内部包私有生命周期方法（onInitialLoad/setupLaunchHandler）
 * 不在门面暴露。</p>
 */
public final class FMLLoader {

    private FMLLoader() {
    }

    /**
     * 启动模组扫描。
     *
     * @param arguments 启动参数表
     * @return 转换服务资源列表（占位）
     */
    public static List<Object> beginModScan(Map<String, ?> arguments) {
        return List.of();
    }

    /**
     * 完成扫描，构建语言加载器与后台扫描处理器。
     *
     * @param layerManager 模块层管理器（IModuleLayerManager 占位）
     * @return 模组资源列表（占位）
     */
    public static List<Object> completeScan(Object layerManager) {
        return List.of();
    }

    /**
     * @return 核心模组提供者（ICoreModProvider 占位）
     */
    public static Object getCoreModProvider() {
        return null;
    }

    /**
     * @return 语言加载提供者（LanguageLoadingProvider 占位）
     */
    public static Object getLanguageLoadingProvider() {
        return null;
    }

    /**
     * @return 启动处理器（CommonLaunchHandler 占位）
     */
    public static Object getLaunchHandler() {
        return null;
    }

    /**
     * 登记访问变换器资源。
     *
     * @param atPath  AT 路径
     * @param modFile 所属模组文件
     */
    public static void addAccessTransformer(Path atPath, ModFile modFile) {
        // 真实 AT 接入 BLOCKED-on-real-MC
    }

    /**
     * @return 当前运行侧别；未初始化返回 null
     */
    public static Dist getDist() {
        return null;
    }

    /**
     * @return 加载期主列表
     */
    public static LoadingModList getLoadingModList() {
        return LoadingModList.get();
    }

    /**
     * @return 游戏目录路径
     */
    public static Path getGamePath() {
        return null;
    }

    /**
     * @return 命名映射方案名
     */
    public static String getNaming() {
        return null;
    }

    /**
     * 按方案名取命名映射函数。
     *
     * @param naming 方案名
     * @return 映射函数（BiFunction 占位），未找到返回空
     */
    public static Optional<Object> getNameFunction(String naming) {
        return Optional.empty();
    }

    /**
     * @return 启动器信息版本
     */
    public static String getLauncherInfo() {
        return "MISSING";
    }

    /**
     * @return 启动器上报的模组列表（占位）
     */
    public static List<Map<String, String>> modLauncherModList() {
        return List.of();
    }

    /**
     * @return 启动处理器名
     */
    public static String launcherHandlerName() {
        return null;
    }

    /**
     * @return 是否生产环境
     */
    public static boolean isProduction() {
        return true;
    }

    /**
     * @return 是否启用安全 jar（1.20.1 上游恒为 true）
     */
    public static boolean isSecureJarEnabled() {
        return true;
    }

    /**
     * @return 版本信息（VersionInfo 占位，待复核）
     */
    public static Object versionInfo() {
        return null;
    }

    /**
     * 游戏层就绪后的回调。
     *
     * @param gameLayer 游戏模块层
     */
    public static void beforeStart(ModuleLayer gameLayer) {
        // 真实启动进度回调 BLOCKED-on-real-MC
    }
}
