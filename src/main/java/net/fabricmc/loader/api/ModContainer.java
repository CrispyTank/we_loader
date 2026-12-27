package net.fabricmc.loader.api;

/**
 * 模组容器兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.ModContainer}。
 *
 * <p>自研兼容实现，内部包装加载器 {@link io.weloader.mod.ModContainer}。</p>
 */
public interface ModContainer {

    /**
     * @return 模组元数据门面
     */
    ModMetadata getMetadata();
}
