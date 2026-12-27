package net.fabricmc.api;

/**
 * 运行环境侧别。对应 Fabric Loader API {@code net.fabricmc.api.EnvType}。
 *
 * <p>自研兼容实现：标注类/成员仅在指定环境加载；无头链路无法感知真实运行侧别时，
 * 门面默认返回 {@link #CLIENT}（安全默认，不做 mappings/渲染假设）。</p>
 */
public enum EnvType {

    /** 客户端环境。 */
    CLIENT,

    /** 专用服务端环境。 */
    SERVER
}
