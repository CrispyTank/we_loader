package io.weloader.core.compat;

import io.weloader.exception.ModEntrypointException;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * 入口实例化解析器：Java 普通类与 Kotlin `object` 单例通用。
 *
 * <p>解析顺序：</p>
 * <ol>
 *   <li>声明式无参构造（含私有构造，setAccessible 后调用）；</li>
 *   <li>Kotlin `object` 编译产物：静态字段 {@code INSTANCE} 持有的单例；</li>
 *   <li>任意可赋值到本类类型的静态字段（兼容 companion 对象等单例写法）；</li>
 *   <li>仍不可用则抛出隔离后的入口异常。</li>
 * </ol>
 *
 * <p>反射失败全部捕获并在调用侧隔离记录，不向 MC 主线程抛出未包装异常。</p>
 */
public final class EntrypointInstantiator {

    private EntrypointInstantiator() {
    }

    /**
     * 解析并实例化入口类。
     *
     * @param mainClass 入口类
     * @param className  入口类全限定名（异常信息用）
     * @return 入口实例
     * @throws ModEntrypointException 无可用构造或单例字段
     */
    public static Object instantiate(Class<?> mainClass, String className) {
        // 1. 无参构造（Java 普通类 / 带公开构造的类）
        // 构造器 / 字段反射解析形参类型时，intermediary 类型链接失败（NCDFE/CNFE）不直接
        // 抛出，回落单例字段路径继续解析（取证：r4 jei/sodium 卡在 getDeclaredConstructor
        // 解析 intermediary 构造器形参类型）。
        try {
            java.lang.reflect.Constructor<?> ctor = mainClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException | LinkageError ctorFailure) {
            // 2. Kotlin object：INSTANCE 静态字段
            Object singleton = readSingletonField(mainClass, "INSTANCE");
            if (singleton != null) {
                return singleton;
            }
            // 3. 兜底：任意静态字段持有本类实例（companion / 手写单例）
            singleton = readStaticInstance(mainClass);
            if (singleton != null) {
                return singleton;
            }
            throw new ModEntrypointException("入口类既无可实例化无参构造，也无可用单例字段: "
                    + className, ctorFailure);
        }
    }

    /**
     * 读取指定名称的静态单例字段。
     *
     * @param type  类
     * @param field 字段名
     * @return 单例实例；字段不存在或值为 null 返回 null
     */
    private static Object readSingletonField(Class<?> type, String field) {
        try {
            Field f = type.getDeclaredField(field);
            if (!Modifier.isStatic(f.getModifiers())) {
                return null;
            }
            f.setAccessible(true);
            Object value = f.get(null);
            return type.isInstance(value) ? value : null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    /**
     * 遍历静态字段，取第一个可赋值到本类类型的实例。
     *
     * @param type 类
     * @return 静态单例；无则返回 null
     */
    public static Object readStaticInstance(Class<?> type) {
        Field[] fields = ReflectionMapping.safeFields(type);
        for (Field f : fields) {
            if (!Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            try {
                f.setAccessible(true);
                Object value = f.get(null);
                if (type.isInstance(value)) {
                    return value;
                }
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // 单个字段读取 / 类型解析失败跳过
            }
        }
        return null;
    }
}
