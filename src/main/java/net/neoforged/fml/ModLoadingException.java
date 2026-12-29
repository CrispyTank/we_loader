package net.neoforged.fml;

/**
 * 模组加载异常门面。对应 FML {@code net.neoforged.fml.ModLoadingException}。
 *
 * <p>自研兼容实现：语言适配器加载模组失败时抛出。上游附带的加载问题清单
 * （{@code ModLoadingIssue}）未在门面建模，待复核。</p>
 */
public class ModLoadingException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造加载异常。
     *
     * @param message 错误描述
     */
    public ModLoadingException(String message) {
        super(message);
    }

    /**
     * 构造加载异常并携带原始原因。
     *
     * @param message 错误描述
     * @param cause   原始原因
     */
    public ModLoadingException(String message, Throwable cause) {
        super(message, cause);
    }
}
