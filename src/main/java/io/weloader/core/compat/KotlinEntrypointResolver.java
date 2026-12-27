package io.weloader.core.compat;

import io.weloader.exception.ModEntrypointException;
import io.weloader.mod.EntrypointRef;
import io.weloader.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * 适配器分流入口解析器：按 {@link EntrypointRef#getAdapter()} 选择解析路径。
 *
 * <p>Java 适配器沿用无参构造 / 静态单例解析；Kotlin 适配器额外覆盖：</p>
 * <ul>
 *   <li>普通类无参构造；</li>
 *   <li>Kotlin `object` 单例：静态字段 {@code INSTANCE}；</li>
 *   <li>companion 对象：外层类静态字段 {@code Companion} 持有的实例；</li>
 *   <li>静态字段 / 静态方法引用：{@code 目标类::成员}，顶层函数引用对应 {@code 文件Kt::函数}。</li>
 * </ul>
 *
 * <p>方法引用若为无参静态方法：调用后取返回值作为入口实例；返回 void 时调用结果不构成
 * 入口实例，按当前边界记为未覆盖（见 wiki 兼容清单），不伪造可调用代理。</p>
 */
public final class KotlinEntrypointResolver {

    private KotlinEntrypointResolver() {
    }

    /**
     * 解析结果：入口类与实例。
     *
     * @param type     入口类
     * @param instance 入口实例
     */
    public record Resolved(Class<?> type, Object instance) {
    }

    /**
     * 按适配器解析入口引用。
     *
     * @param loader 模组类加载器
     * @param ref    入口引用
     * @param modId  模组 id（异常信息用）
     * @return 解析结果
     * @throws ModEntrypointException 解析失败
     */
    public static Resolved resolve(ClassLoader loader, EntrypointRef ref, String modId) {
        String value = ref.getValue();
        if (value == null || value.isBlank()) {
            throw new ModEntrypointException("模组 [" + modId + "] 入口值为空: " + ref);
        }
        if (ref.isKotlin()) {
            Log.info("adapter=kotlin 解析入口: " + value);
        }
        if (ref.getMember() != null) {
            Class<?> target = loadClass(loader, ref.getTargetClass(), modId);
            Object instance = resolveMember(target, ref.getMember(), value);
            return new Resolved(target, instance);
        }
        Class<?> type = loadClass(loader, ref.getTargetClass(), modId);
        Object instance = ref.isKotlin()
                ? resolveKotlinObject(type, value)
                : EntrypointInstantiator.instantiate(type, value);
        return new Resolved(type, instance);
    }

    private static Class<?> loadClass(ClassLoader loader, String name, String modId) {
        try {
            return Class.forName(name, false, loader);
        } catch (ClassNotFoundException e) {
            throw new ModEntrypointException("模组 [" + modId + "] 入口类不存在: " + name, e);
        }
    }

    /**
     * Kotlin 路径：object INSTANCE → companion → 无参构造 → 任意静态字段。
     *
     * <p>object 单例的私有构造虽可反射调用，但不能据此创建第二个实例，因此 INSTANCE
     * 优先于构造。</p>
     */
    private static Object resolveKotlinObject(Class<?> type, String value) {
        // 1. object 单例 INSTANCE
        Object singleton = readStaticField(type, "INSTANCE", false);
        if (singleton != null) {
            return singleton;
        }
        // 2. companion 对象：外层类静态 Companion 字段
        Object companion = readStaticField(type, "Companion", true);
        if (companion != null) {
            return companion;
        }
        // 3. 无参构造（普通 Kotlin 类）
        try {
            java.lang.reflect.Constructor<?> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException ignored) {
            // 继续向下找单例
        }
        // 4. 兜底：任意静态字段持有可赋值实例
        singleton = EntrypointInstantiator.readStaticInstance(type);
        if (singleton != null) {
            return singleton;
        }
        throw new ModEntrypointException("Kotlin 入口既无可实例化无参构造，也无 object/companion 单例: "
                + value);
    }

    /**
     * 解析 {@code 目标类::成员}：优先静态方法，其次静态字段。
     */
    private static Object resolveMember(Class<?> target, String member, String value) {
        Method method = findStaticMethod(target, member);
        if (method != null) {
            method.setAccessible(true);
            try {
                Object result = method.invoke(null);
                if (result != null) {
                    return result;
                }
                throw new ModEntrypointException("静态方法引用返回 void，不能作为入口实例: " + value);
            } catch (ReflectiveOperationException e) {
                throw new ModEntrypointException("静态方法引用调用失败: " + value, e);
            }
        }
        Object fieldValue = readStaticField(target, member, true);
        if (fieldValue != null) {
            return fieldValue;
        }
        throw new ModEntrypointException("未找到静态方法或静态字段: " + value);
    }

    private static Method findStaticMethod(Class<?> type, String name) {
        for (Method m : type.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) && m.getName().equals(name)
                    && m.getParameterCount() == 0) {
                return m;
            }
        }
        return null;
    }

    /**
     * 读取静态字段；{@code looseType} 为 true 时不要求字段值可赋值到本类。
     */
    private static Object readStaticField(Class<?> type, String field, boolean looseType) {
        try {
            Field f = type.getDeclaredField(field);
            if (!Modifier.isStatic(f.getModifiers())) {
                return null;
            }
            f.setAccessible(true);
            Object value = f.get(null);
            if (value == null) {
                return null;
            }
            return looseType || type.isInstance(value) ? value : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
