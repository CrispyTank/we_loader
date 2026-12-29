package net.neoforged.neoforgespi.locating;

import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 模组文件门面。对应上游 {@code net.neoforged.neoforgespi.locating.IModFile}。
 *
 * <p>自研兼容实现：jar 内容句柄（{@code JarContents}）、发现属性
 * （{@code ModFileDiscoveryAttributes}）未在本地建模，以 {@code Object} 占位，待复核。</p>
 */
public interface IModFile {

    /**
     * @return 文件唯一标识
     */
    String getId();

    /**
     * @return jar 内容句柄（JarContents 占位）
     */
    Object getContents();

    /**
     * @return 字符串替换表供应商
     */
    Supplier<Map<String, Object>> getSubstitutionMap();

    /**
     * @return 文件类型
     */
    Type getType();

    /**
     * @return 底层文件路径
     */
    Path getFilePath();

    /**
     * @return 文件内模组信息列表
     */
    List<IModInfo> getModInfos();

    /**
     * @return 类扫描结果
     */
    ModFileScanData getScanResult();

    /**
     * @return 原始文件名
     */
    String getFileName();

    /**
     * @return 发现属性（占位）
     */
    Object getDiscoveryAttributes();

    /**
     * @return 文件元信息
     */
    IModFileInfo getModFileInfo();

    /**
     * 模组文件类型。
     */
    enum Type {
        /** 模组代码，载入游戏模块层。 */
        MOD,
        /** 库，可在插件层提供语言适配器。 */
        LIBRARY,
        /** 可引用 MC 代码的游戏库，载入游戏模块层。 */
        GAMELIBRARY
    }
}
