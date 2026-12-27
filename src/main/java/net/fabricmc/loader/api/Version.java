package net.fabricmc.loader.api;

/**
 * 模组版本号兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.Version}。
 *
 * <p>自研兼容实现，由加载器内部 {@link io.weloader.mod.ModMetadata} 的版本字段支撑；
 * 未实现版本范围解析与比较能力（当前运行时不提供，见支持矩阵缺口清单）。</p>
 */
public interface Version {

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
}
