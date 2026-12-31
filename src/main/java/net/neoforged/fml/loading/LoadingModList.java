package net.neoforged.fml.loading;

import net.neoforged.fml.ModInfo;
import net.neoforged.neoforgespi.locating.IModFile;

import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * 加载期模组主列表门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.loading.LoadingModList}。
 *
 * <p>自研兼容实现：公开成员签名按 1.20.1 上游源码对齐。上游加载异常类型
 * （{@code EarlyLoadingException}）未在本地建模，{@link #getErrors()} 以 {@code List<Object>}
 * 占位，待复核；真实发现/资源查找链路 BLOCKED-on-real-MC。</p>
 */
public final class LoadingModList {

    private static LoadingModList INSTANCE;

    private final List<ModFileInfo> modFiles = new ArrayList<>();
    private final List<ModInfo> sortedList = new ArrayList<>();
    private final List<Object> preLoadErrors = new ArrayList<>();
    private List<IModFile> brokenFiles = new ArrayList<>();

    private LoadingModList() {
    }

    /**
     * @return 加载期主列表单例；未初始化返回 null
     */
    public static LoadingModList get() {
        return INSTANCE;
    }

    /**
     * 构造（或重置）加载期主列表。
     *
     * @param modFiles          模组文件（上游 {@code List<ModFile>} 占位）
     * @param sortedList        排序后模组信息
     * @param earlyError        早期加载异常（上游 {@code EarlyLoadingException} 占位，可空）
     * @return 主列表单例
     */
    public static LoadingModList of(List<?> modFiles, List<ModInfo> sortedList, Object earlyError) {
        INSTANCE = new LoadingModList();
        INSTANCE.sortedList.addAll(sortedList == null ? List.of() : sortedList);
        if (earlyError != null) {
            INSTANCE.preLoadErrors.add(earlyError);
        }
        return INSTANCE;
    }

    /**
     * @return 文件信息列表
     */
    public List<ModFileInfo> getModFiles() {
        return modFiles;
    }

    /**
     * 按类名在已加载文件中查找资源路径。
     *
     * @param className 类/资源名
     * @return 路径；不存在返回 null
     */
    public Path findResource(String className) {
        return null;
    }

    /**
     * 按资源名在全部文件中枚举 URL。
     *
     * @param resName 资源名
     * @return URL 枚举（真实类路径查找 BLOCKED-on-real-MC）
     */
    public Enumeration<URL> findAllURLsForResource(String resName) {
        return java.util.Collections.emptyEnumeration();
    }

    /**
     * 按模组 id 查文件信息。
     *
     * @param modid 模组 id
     * @return 文件信息；不存在返回 null
     */
    public ModFileInfo getModFileById(String modid) {
        return null;
    }

    /**
     * @return 排序后的模组信息列表
     */
    public List<ModInfo> getMods() {
        return sortedList;
    }

    /**
     * @return 加载期错误列表（元素类型 EarlyLoadingException 占位，待复核）
     */
    public List<Object> getErrors() {
        return preLoadErrors;
    }

    /**
     * 登记损坏文件列表。
     *
     * @param brokenFiles 损坏文件
     */
    public void setBrokenFiles(List<IModFile> brokenFiles) {
        this.brokenFiles = brokenFiles;
    }

    /**
     * @return 损坏文件列表
     */
    public List<IModFile> getBrokenFiles() {
        return brokenFiles;
    }
}
