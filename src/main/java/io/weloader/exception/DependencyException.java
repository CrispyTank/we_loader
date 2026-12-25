package io.weloader.exception;

/**
 * 依赖解析异常：缺失依赖、循环依赖、版本范围不匹配。
 */
public class DependencyException extends WeLoaderException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造依赖异常。
     *
     * @param message 错误描述（含缺失 id / 环路径 / 版本对比）
     */
    public DependencyException(String message) {
        super(message);
    }

    /**
     * 构造依赖异常并携带原始原因。
     *
     * @param message 错误描述
     * @param cause   原始异常
     */
    public DependencyException(String message, Throwable cause) {
        super(message, cause);
    }
}
