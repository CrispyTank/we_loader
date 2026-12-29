package net.neoforged.fml.config;

/**
 * 配置规范门面。对应上游 {@code net.neoforged.fml.config.IConfigSpec}。
 *
 * <p>自研兼容实现：底层 NightConfig 配置对象（{@code CommentedConfig}）未在本地建模，
 * 相关参数以 {@code Object} 占位；规范校验/修正链路待真实配置树复核（BLOCKED-on-real-MC）。</p>
 */
public interface IConfigSpec {

    /**
     * @return 规范是否为空
     */
    boolean isEmpty();

    /**
     * 在给定配置上下文中校验规范。
     *
     * @param config 所属配置
     */
    void validateSpec(ModConfig config);

    /**
     * 校验配置是否正确。
     *
     * @param config 原始配置（占位）
     * @return 正确返回 true
     */
    boolean isCorrect(Object config);

    /**
     * 修正配置（仅在 {@link #isCorrect} 返回 false 时调用）。
     *
     * @param config 原始配置（占位）
     */
    void correct(Object config);

    /**
     * 把规范数据更新到已加载配置。
     *
     * @param config 已加载配置；未加载为 null
     */
    void acceptConfig(ILoadedConfig config);

    /**
     * 已加载配置句柄门面。
     */
    interface ILoadedConfig {

        /**
         * @return 当前配置对象（CommentedConfig 占位）
         */
        Object config();

        /**
         * 保存当前值并派发配置重载事件。
         */
        void save();
    }
}
