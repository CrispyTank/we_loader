package io.weloader.mod;

/**
 * 模组来源格式。
 */
public enum ModSource {

    /** WE Loader 原生格式（we.mod.json + 注解类）。 */
    WE,

    /** Fabric 格式（fabric.mod.json）。 */
    FABRIC,

    /** NeoForge 格式（neoforge.mods.toml / mods.toml）。 */
    NEOFORGE
}
