package io.weloader.exception;

/**
 * WE Loader 全部受检型运行时异常的根类型。
 * 所有加载器内部抛出的业务异常都应继承本类，便于上层统一捕获。
 */
public class WeLoaderException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造异常。
     *
     * @param message 错误描述（须包含模组 id 与失败原因）
     */
    public WeLoaderException(String message) {
        super(message);
    }

    /**
     * 构造异常并携带原始原因。
     *
     * @param message 错误描述
     * @param cause   原始异常
     */
    public WeLoaderException(String message, Throwable cause) {
        super(message, cause);
    }
}
