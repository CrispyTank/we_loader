package net.fabricmc.loader.api;

import io.weloader.core.compat.fabric.DefaultLanguageAdapter;

/**
 * 语言适配器接口。对应 Fabric Loader API {@code net.fabricmc.loader.api.LanguageAdapter}。
 *
 * <p>自研兼容实现：默认适配器走无参构造 / 静态单例解析；Kotlin 适配器由
 * {@code KotlinEntrypointResolver} 承载。上游 FLK 注册的 {@code kotlin} 适配器
 * 实现类不在本加载器内分发（合规边界：不分发上游 FLK 构件）。</p>
 */
public interface LanguageAdapter {

    /**
     * 由入口值创建实例。
     *
     * @param mod   所属模组容器门面
     * @param value 入口值（类名或成员引用）
     * @param type  期望入口类型
     * @param <T>   入口类型
     * @return 入口实例
     * @throws LanguageAdapterException 创建失败
     */
    <T> T create(ModContainer mod, String value, Class<T> type) throws LanguageAdapterException;

    /**
     * 默认（Java）适配器。
     *
     * @return 静态默认适配器实例
     */
    static LanguageAdapter getDefault() {
        return DefaultLanguageAdapter.INSTANCE;
    }
}
