package com.terraformersmc.modmenu.api;

/**
 * 模组配置界面工厂（自研兼容门面）。
 *
 * <p>对应上游 ModMenu API {@code ModConfigScreenFactory}：在上游契约中工厂产出 Screen 子类；
 * 本门面以 {@code Object} 占位，真实界面类型绑定 MC 运行时，标 {@code BLOCKED-on-real-MC}。</p>
 *
 * @param <T> 配置界面实例类型（上游为 Screen 子类，本层占位为 Object）
 */
public interface ModConfigScreenFactory<T> extends ConfigScreenFactory<T> {

    /**
     * 由父界面构造配置界面（上游 {@code create(Screen)} 抽象方法）。
     *
     * @param parent 父界面实例（上游 Screen；本层 Object 占位）
     * @return 配置界面实例（上游 Screen；本层 Object 占位）
     */
    T create(Object parent);

    @Override
    default T createScreen(Object parent) {
        return create(parent);
    }

    /**
     * 空工厂：返回 {@code null} 界面（上游 {@code ModConfigScreenFactory.empty()} 语义）。
     *
     * @param <T> 界面实例类型占位
     * @return 空工厂
     */
    static <T> ModConfigScreenFactory<T> empty() {
        return parent -> null;
    }
}
