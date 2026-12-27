package net.fabricmc.loader.api;

/**
 * 入口点解析/调用异常。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.EntrypointException}。
 *
 * <p>自研兼容实现：运行时异常，记录来源 entrypoint key。</p>
 */
public class EntrypointException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String key;

    /**
     * @param message 错误描述
     * @param key     来源 entrypoint key
     */
    public EntrypointException(String message, String key) {
        super(message);
        this.key = key;
    }

    /**
     * @param message 错误描述
     * @param cause   原始原因
     * @param key     来源 entrypoint key
     */
    public EntrypointException(String message, Throwable cause, String key) {
        super(message, cause);
        this.key = key;
    }

    /**
     * @return 来源 entrypoint key；缺失返回 null
     */
    public String getKey() {
        return key;
    }
}
