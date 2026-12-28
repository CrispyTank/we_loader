package net.neoforged.fml;

/**
 * NeoForge 模组信息门面。对应 FML {@code net.neoforged.fml.ModInfo}。
 *
 * <p>自研兼容实现，字段由内部 {@link io.weloader.mod.ModMetadata} 支撑。
 * 上游全量方法集（描述符、许可证、联系人、环境等）未在二进制取得复核，现有壳方法保留、
 * 其余成员待复核，不编造；BLOCKED-on-real-MC。</p>
 */
public interface ModInfo {

    /**
     * @return 模组 id
     */
    String getModId();

    /**
     * @return 模组显示名
     */
    String getDisplayName();

    /**
     * @return 版本字符串
     */
    String getVersionString();
}
