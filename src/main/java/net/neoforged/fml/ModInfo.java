package net.neoforged.fml;

import net.neoforged.neoforgespi.language.IModInfo;

/**
 * NeoForge 模组信息门面。对应上游
 * {@code net.neoforged.fml.loading.moddiscovery.ModInfo}。
 *
 * <p>自研兼容实现：完整透传 {@link IModInfo} 成员；底层元数据由内部
 * {@link io.weloader.mod.ModMetadata} 支撑，取不到的字段返回安全默认值。</p>
 */
public interface ModInfo extends IModInfo {

    /**
     * @return 版本字符串（便捷访问器；上游 {@link #getVersion()} 为 maven ArtifactVersion）
     */
    String getVersionString();
}
