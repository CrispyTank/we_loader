package io.weloader.exception;

/**
 * 注册表重复注册异常：同一 id 被注册两次时抛出，属于加载异常的细分类型。
 */
public class DuplicateRegistrationException extends ModLoadException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造重复注册异常。
     *
     * @param message 错误描述（含重复的 id）
     */
    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
