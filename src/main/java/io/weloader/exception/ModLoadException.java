package io.weloader.exception;

/**
 * 模组加载阶段异常：类找不到、实例化失败、状态非法、注册表重复注册等。
 */
public class ModLoadException extends WeLoaderException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造加载异常。
     *
     * @param message 错误描述
     */
    public ModLoadException(String message) {
        super(message);
    }

    /**
     * 构造加载异常并携带原始原因。
     *
     * @param message 错误描述
     * @param cause   原始异常
     */
    public ModLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
