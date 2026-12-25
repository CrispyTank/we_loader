package io.weloader.mod;

/**
 * 模组在加载流程中的状态。
 */
public enum ModState {

    /** 已发现，尚未解析依赖。 */
    DISCOVERED,

    /** 依赖解析完成。 */
    RESOLVED,

    /** 类已加载、实例已创建。 */
    LOADED,

    /** 生命周期初始化完成。 */
    INITIALIZED,

    /** 加载失败。 */
    FAILED,

    /** 已关闭。 */
    CLOSED
}
