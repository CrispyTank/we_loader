package net.fabricmc.loader.util.version;

/**
 * 版本串解析失败异常。对应 Fabric Loader API
 * {@code net.fabricmc.loader.util.version.VersionParsingException}。
 *
 * <p>自研兼容实现：受检异常，供版本谓词/语义版本解析抛出。</p>
 */
public class VersionParsingException extends Exception {
    private static final long serialVersionUID = 1L;

    /** 构造无原因异常。 */
    public VersionParsingException() {
        super();
    }

    /**
     * @param message 错误描述
     */
    public VersionParsingException(String message) {
        super(message);
    }

    /**
     * @param message 错误描述
     * @param cause   原始原因
     */
    public VersionParsingException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * @param cause 原始原因
     */
    public VersionParsingException(Throwable cause) {
        super(cause);
    }
}
