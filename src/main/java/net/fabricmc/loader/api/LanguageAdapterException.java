package net.fabricmc.loader.api;

/**
 * 语言适配器创建失败异常。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.LanguageAdapterException}。
 *
 * <p>自研兼容实现：受检异常，供入口适配器（java/kotlin 等）实例化失败抛出。</p>
 */
public class LanguageAdapterException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * @param message 错误描述
     */
    public LanguageAdapterException(String message) {
        super(message);
    }

    /**
     * @param cause 原始原因
     */
    public LanguageAdapterException(Throwable cause) {
        super(cause);
    }

    /**
     * @param message 错误描述
     * @param cause   原始原因
     */
    public LanguageAdapterException(String message, Throwable cause) {
        super(message, cause);
    }
}
