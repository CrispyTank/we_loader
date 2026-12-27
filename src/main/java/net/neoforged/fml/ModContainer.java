package net.neoforged.fml;

/**
 * NeoForge 模组容器门面。对应 FML {@code net.neoforged.fml.ModContainer}。
 */
public interface ModContainer {

    /**
     * @return 模组 id
     */
    String getModId();

    /**
     * @return 模组信息
     */
    ModInfo getModInfo();
}
