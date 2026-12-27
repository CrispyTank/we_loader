package io.weloader.core.compat.fabric;

import io.weloader.core.compat.EntrypointInstantiator;
import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.LanguageAdapterException;
import net.fabricmc.loader.api.ModContainer;

/**
 * 默认 Java 语言适配器：无参构造 / 静态单例解析。
 *
 * <p>自研兼容实现，不引用上游适配器构件；反射失败包装为 {@link LanguageAdapterException}。</p>
 */
public final class DefaultLanguageAdapter implements LanguageAdapter {

    /** 全局单例。 */
    public static final LanguageAdapter INSTANCE = new DefaultLanguageAdapter();

    private DefaultLanguageAdapter() {
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T create(ModContainer mod, String value, Class<T> type) throws LanguageAdapterException {
        if (value == null || value.isBlank()) {
            throw new LanguageAdapterException("入口值为空");
        }
        try {
            Class<?> clazz = Class.forName(value, false, type.getClassLoader());
            Object instance = EntrypointInstantiator.instantiate(clazz, value);
            if (type.isInstance(instance)) {
                return (T) instance;
            }
            throw new LanguageAdapterException("入口类型不符: 期望 " + type.getName() + "，实际 "
                    + (instance == null ? "null" : instance.getClass().getName()));
        } catch (LanguageAdapterException e) {
            throw e;
        } catch (Throwable t) {
            throw new LanguageAdapterException("默认适配器创建失败: " + value, t);
        }
    }
}
