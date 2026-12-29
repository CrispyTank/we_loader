package net.fabricmc.loader.api;

import net.fabricmc.loader.util.version.VersionParsingException;

/**
 * 模组版本号兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.Version}。
 *
 * <p>自研兼容实现，由加载器内部 {@link io.weloader.mod.ModMetadata} 的版本字段支撑；
 * 语义分段比较委托 {@code io.weloader.resolve.VersionRange} 与 {@code SemanticVersion}，
 * 区间/通配/`^`/`~`/比较符/AND/OR 组合与预发布次序已落地；构建元数据 {@code +} 排序细则待复核。</p>
 */
public interface Version extends Comparable<Version> {

    /**
     * @return 可读版本字符串
     */
    String getFriendlyString();

    /**
     * 由可读字符串构造版本门面。
     *
     * @param friendly 可读版本串
     * @return 版本门面
     */
    static Version of(String friendly) {
        return new io.weloader.core.compat.fabric.FabricVersion(friendly == null ? "1.0.0" : friendly);
    }

    /**
     * 解析版本串。自研兼容实现：不做语义校验，空串回落 {@code 1.0.0}；
     * 保留上游受检异常签名位。
     *
     * @param friendly 可读版本串
     * @return 版本门面
     * @throws VersionParsingException 保留签名位；当前不抛出（解析策略待复核）
     */
    static Version parse(String friendly) throws VersionParsingException {
        return of(friendly);
    }

    @Override
    default int compareTo(Version other) {
        if (other == null) {
            return 1;
        }
        return getFriendlyString().compareTo(other.getFriendlyString());
    }
}
