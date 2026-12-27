package net.neoforged.fml;

/**
 * NeoForge 模组信息门面。对应 FML {@code net.neoforged.fml.ModInfo}。
 *
 * <p>自研兼容实现，字段由内部 {@link io.weloader.mod.ModMetadata} 支撑。</p>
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
