package net.fabricmc.loader.api;

import java.util.List;

/**
 * 模组元数据兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.ModMetadata}。
 *
 * <p>自研兼容实现，字段由加载器内部 {@link io.weloader.mod.ModMetadata} 支撑；
 * 依赖表、入口点列表等未在门面暴露的能力见支持矩阵缺口清单。</p>
 */
public interface ModMetadata {

    /**
     * @return 模组 id
     */
    String getId();

    /**
     * @return 模组显示名
     */
    String getName();

    /**
     * @return 版本门面
     */
    Version getVersion();

    /**
     * @return 作者列表
     */
    List<String> getAuthors();

    /**
     * @return 模组描述
     */
    String getDescription();

    /**
     * @return 贡献者列表
     */
    List<String> getContributors();

    /**
     * @return 必需依赖模组 id 列表（仅记录元数据，不做版本范围解析）
     */
    List<String> getDepends();
}
