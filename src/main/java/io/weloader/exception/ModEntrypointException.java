package io.weloader.exception;

/**
 * 模组入口调用异常：入口类不存在、入口方法反射调用失败、入口方法抛错等。
 */
public class ModEntrypointException extends WeLoaderException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造入口异常。
     *
     * @param message 错误描述
     */
    public ModEntrypointException(String message) {
        super(message);
    }

    /**
     * 构造入口异常并携带原始原因。
     *
     * @param message 错误描述
     * @param cause   原始异常
     */
    public ModEntrypointException(String message, Throwable cause) {
        super(message, cause);
    }
}
