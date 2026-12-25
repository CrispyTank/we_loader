package io.weloader.exception;

/**
 * 模组元数据解析失败异常：坏 JSON、坏 TOML、缺必填字段、字段类型不合法等。
 */
public class ModParseException extends WeLoaderException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造解析异常。
     *
     * @param message 错误描述
     */
    public ModParseException(String message) {
        super(message);
    }

    /**
     * 构造解析异常并携带原始原因。
     *
     * @param message 错误描述
     * @param cause   原始异常
     */
    public ModParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
