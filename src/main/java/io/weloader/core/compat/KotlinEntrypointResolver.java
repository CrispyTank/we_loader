package io.weloader.core.compat;

import io.weloader.exception.ModEntrypointException;
import io.weloader.mod.EntrypointRef;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * 适配器分流入口解析器：按 {@link EntrypointRef#getAdapter()} 选择解析路径。
 *
 * <p>Java 适配器沿用无参构造 / 静态单例解析；Kotlin 适配器对齐 FLK {@code KotlinAdapter}
 * 规则覆盖：</p>
 * <ul>
 *   <li>句柄格式校验：{@code ::} 至多出现一次，否则记为非法句柄；</li>
 *   <li>普通类无参构造；Kotlin `object` 单例 {@code INSTANCE}；companion {@code Companion} 字段；</li>
 *   <li>静态方法 / 静态字段引用（含顶层函数/属性编译产物 {@code FileKt::成员}）；</li>
 *   <li>objectInstance 为 null 时回落默认 Java 适配器；</li>
 *   <li>实例成员方法 / 实例属性解析；字段与方法同名歧义报错；</li>
 *   <li>companion 对象成员引用；函数式接口句柄代理（MethodHandleProxies）。</li>
 * </ul>
 *
 * <p>反射失败全部包装为 {@link ModEntrypointException} 隔离抛出；不伪造可调用代理。</p>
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
     * 按适配器解析入口引用（无目标类型上下文，不生成函数式接口代理）。
     *
     * @param loader 模组类加载器
     * @param ref    入口引用
     * @param modId  模组 id（异常信息用）
     * @return 解析结果
     * @throws ModEntrypointException 解析失败
     */
    public static Resolved resolve(ClassLoader loader, EntrypointRef ref, String modId) {
        return resolve(loader, ref, modId, null);
    }

    /**
     * 按适配器解析入口引用，可带期望入口类型（用于函数式接口句柄代理）。
     *
     * @param loader    模组类加载器
     * @param ref       入口引用
     * @param modId     模组 id（异常信息用）
     * @param targetType 期望入口类型；null 表示不做代理
     * @return 解析结果
     * @throws ModEntrypointException 解析失败
     */
    public static Resolved resolve(ClassLoader loader, EntrypointRef ref, String modId,
                                   Class<?> targetType) {
        String value = ref.getValue();
        if (value == null || value.isBlank()) {
            throw new ModEntrypointException("模组 [" + modId + "] 入口值为空: " + ref);
        }
        validateHandleFormat(value, modId);
        if (ref.isKotlin()) {
            Log.info("adapter=kotlin 解析入口: " + value);
        }
        if (ref.getMember() != null) {
            Class<?> target = loadClass(loader, ref.getTargetClass(), modId);
            Object instance = resolveMember(target, ref.getMember(), value, targetType, modId);
            return new Resolved(target, instance);
        }
        Class<?> type = loadClass(loader, ref.getTargetClass(), modId);
        Object instance = ref.isKotlin()
                ? resolveKotlinObject(type, value, modId)
                : EntrypointInstantiator.instantiate(type, value);
        return new Resolved(type, instance);
    }

    /**
     * 校验句柄格式：{@code ::} 至多出现一次（段数 ≤2）。
     */
    private static void validateHandleFormat(String value, String modId) {
        int first = value.indexOf("::");
        if (first >= 0 && value.indexOf("::", first + 2) >= 0) {
            throw new ModEntrypointException("模组 [" + modId + "] Invalid handle format: " + value);
        }
    }

    /**
     * 加载入口类：入口类自身一般是模组类，保持原有行为；仅当类名确为 intermediary MC 形态时
     * 经注册表翻译成 obf 名再加载。翻译未命中保留原名，交由 {@link ClassNotFoundException} 原路径归类。
     *
     * <p>反射枚举 / 字段方法类型解析的链接期失败由 {@link ReflectionMapping} 统一隔离；
     * 字节码内联的 MC 类引用由 JVM 懒解析，不在本触点覆盖。</p>
     */
    private static Class<?> loadClass(ClassLoader loader, String name, String modId) {
        String resolved = MappingRegistry.getInstance().resolveBinaryClassName(name);
        try {
            return Class.forName(resolved, false, loader);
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
    private static Object resolveKotlinObject(Class<?> type, String value, String modId) {
        Object singleton = readStaticField(type, "INSTANCE", false);
        if (singleton != null) {
            return singleton;
        }
        Object companion = readStaticField(type, "Companion", true);
        if (companion != null) {
            return companion;
        }
        try {
            java.lang.reflect.Constructor<?> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // 构造器反射解析失败，继续向下找单例
        }
        singleton = EntrypointInstantiator.readStaticInstance(type);
        if (singleton != null) {
            return singleton;
        }
        throw new ModEntrypointException("Kotlin 入口既无可实例化无参构造，也无 object/companion 单例: "
                + value);
    }

    /**
     * 解析 {@code 目标类::成员}：静态方法 → 静态字段 → companion 成员 → 实例成员；
     * 字段与方法同名时抛歧义异常。
     */
    private static Object resolveMember(Class<?> target, String member, String value,
                                        Class<?> targetType, String modId) {
        List<Method> methods = findMethods(target, member);
        List<Field> fields = findFields(target, member);

        // 同名既命中方法又命中字段 → 歧义
        if (!methods.isEmpty() && !fields.isEmpty()) {
            throw new ModEntrypointException("成员引用 refers to both field and method: " + value);
        }

        if (!methods.isEmpty()) {
            Method method = pickSingle(methods, value, "方法");
            return resolveMethodReference(target, method, value, targetType, modId);
        }
        if (!fields.isEmpty()) {
            Field field = pickSingle(fields, value, "字段");
            return resolveFieldReference(target, field, value);
        }

        // 回落：companion 对象实例上的成员
        Object companion = readStaticField(target, "Companion", true);
        if (companion != null) {
            Object onCompanion = resolveMemberOnInstance(companion.getClass(), member, companion, value, targetType);
            if (onCompanion != null) {
                return onCompanion;
            }
        }

        // 回落默认适配器：objectInstance 为 null 时按普通 Java 实例解析
        Object fallback = defaultAdapterInstance(target, modId);
        if (fallback != null) {
            Object onInstance = resolveMemberOnInstance(target, member, fallback, value, targetType);
            if (onInstance != null) {
                return onInstance;
            }
        }
        throw new ModEntrypointException("未找到静态方法或静态字段: " + value);
    }

    private static Object resolveFieldReference(Class<?> target, Field field, String value) {
        try {
            field.setAccessible(true);
            if (Modifier.isStatic(field.getModifiers())) {
                Object fieldValue = field.get(null);
                if (fieldValue != null) {
                    return fieldValue;
                }
                throw new ModEntrypointException("静态字段引用值为 null: " + value);
            }
            // 实例字段：需要先取得实例
            Object instance = defaultAdapterInstance(target, "");
            if (instance != null) {
                return field.get(instance);
            }
            throw new ModEntrypointException("实例字段缺少可构造实例: " + value);
        } catch (ReflectiveOperationException e) {
            throw new ModEntrypointException("字段引用读取失败: " + value, e);
        }
    }

    private static Object resolveMethodReference(Class<?> target, Method method, String value,
                                                 Class<?> targetType, String modId) {
        method.setAccessible(true);
        try {
            boolean isStatic = Modifier.isStatic(method.getModifiers());
            Object instance = isStatic ? null : defaultAdapterInstance(target, modId);
            if (instance == null && !isStatic) {
                throw new ModEntrypointException("实例方法缺少可构造实例: " + value);
            }
            // 目标为函数式接口时，优先把方法引用绑定为句柄代理（方法引用语义）
            if (targetType != null && targetType.isInterface()) {
                Object proxy = tryProxy(targetType, target, method, instance, value);
                if (proxy != null) {
                    return proxy;
                }
            }
            if (method.getParameterCount() == 0) {
                Object result = isStatic ? method.invoke(null) : method.invoke(instance);
                if (result != null) {
                    return result;
                }
                throw new ModEntrypointException("方法引用返回 void，不能作为入口实例: " + value);
            }
            throw new ModEntrypointException("带参方法引用无法解析为入口: " + value);
        } catch (ModEntrypointException e) {
            throw e;
        } catch (ReflectiveOperationException e) {
            throw new ModEntrypointException("方法引用调用失败: " + value, e);
        }
    }

    private static Object resolveMemberOnInstance(Class<?> type, String member, Object instance,
                                                  String value, Class<?> targetType) {
        List<Method> methods = findMethods(type, member);
        List<Field> fields = findFields(type, member);
        if (!methods.isEmpty() && !fields.isEmpty()) {
            throw new ModEntrypointException("成员引用 refers to both field and method: " + value);
        }
        if (!fields.isEmpty()) {
            try {
                Field field = fields.get(0);
                field.setAccessible(true);
                return field.get(instance);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
        if (!methods.isEmpty()) {
            Method method = methods.get(0);
            method.setAccessible(true);
            try {
                if (method.getParameterCount() == 0) {
                    Object result = method.invoke(instance);
                    return result != null ? result : tryProxy(targetType, type, method, instance, value);
                }
                return tryProxy(targetType, type, method, instance, value);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 尝试把方法引用代理为函数式接口实例（支持单参 / 多参方法引用）。
     *
     * <p>目标类型必须是含唯一抽象方法的接口；否则返回 null（调用侧继续走常规解析）。
     * 代理前校验 SAM 与引用方法的参数数量、参数类型可赋值性与返回类型可赋值性；
     * 签名不符抛 {@link ModEntrypointException}。</p>
     */
    private static Object tryProxy(Class<?> targetType, Class<?> owner, Method method,
                                   Object instance, String value) {
        if (targetType == null || !targetType.isInterface()) {
            return null;
        }
        Method sam = findSingleAbstract(targetType);
        if (sam == null) {
            throw new ModEntrypointException("目标类型不是函数式接口（缺少唯一抽象方法）: "
                    + targetType.getName());
        }
        if (!signatureCompatible(sam, method)) {
            throw new ModEntrypointException("方法引用签名与函数式接口不符: " + value
                    + "（接口 " + sam.getName() + "，引用 " + method + "）");
        }
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            MethodHandle handle = lookup.unreflect(method);
            if (instance != null) {
                handle = handle.bindTo(instance);
            }
            return java.lang.invoke.MethodHandleProxies.asInterfaceInstance(targetType, handle);
        } catch (ModEntrypointException e) {
            throw e;
        } catch (Throwable t) {
            throw new ModEntrypointException("函数式接口代理失败: " + value, t);
        }
    }

    /**
     * 取接口的唯一抽象方法；非函数式接口（0 个或多个抽象方法）返回 null。
     */
    private static Method findSingleAbstract(Class<?> type) {
        List<Method> abstracts = new ArrayList<>();
        for (Method m : type.getMethods()) {
            if (Modifier.isAbstract(m.getModifiers())) {
                abstracts.add(m);
            }
        }
        return abstracts.size() == 1 ? abstracts.get(0) : null;
    }

    /**
     * 校验引用方法能否适配 SAM：参数数量一致、每个实参类型可赋给形参、返回类型可赋给 SAM 返回。
     */
    private static boolean signatureCompatible(Method sam, Method reference) {
        Class<?>[] samParams = sam.getParameterTypes();
        Class<?>[] refParams = reference.getParameterTypes();
        if (samParams.length != refParams.length) {
            return false;
        }
        for (int i = 0; i < samParams.length; i++) {
            if (!samParams[i].isAssignableFrom(refParams[i])) {
                return false;
            }
        }
        Class<?> samReturn = sam.getReturnType();
        if (samReturn != void.class && !samReturn.isAssignableFrom(reference.getReturnType())) {
            return false;
        }
        return true;
    }

    /**
     * 回落默认适配器：无参构造 / 静态单例取得实例。
     */
    private static Object defaultAdapterInstance(Class<?> type, String modId) {
        try {
            return EntrypointInstantiator.instantiate(type, type.getName());
        } catch (ModEntrypointException e) {
            return null;
        }
    }

    private static List<Method> findMethods(Class<?> type, String member) {
        List<Method> out = new ArrayList<>();
        for (Method m : ReflectionMapping.safeMethods(type)) {
            try {
                if (m.getName().equals(member)) {
                    out.add(m);
                }
            } catch (LinkageError | RuntimeException ignored) {
                // 单条方法类型解析失败跳过
            }
        }
        return out;
    }

    private static List<Field> findFields(Class<?> type, String member) {
        List<Field> out = new ArrayList<>();
        for (Field f : ReflectionMapping.safeFields(type)) {
            try {
                if (f.getName().equals(member)) {
                    out.add(f);
                }
            } catch (LinkageError | RuntimeException ignored) {
                // 单条字段类型解析失败跳过
            }
        }
        return out;
    }

    private static <T> T pickSingle(List<T> list, String value, String kind) {
        if (list.size() == 1) {
            return list.get(0);
        }
        throw new ModEntrypointException("同名" + kind + "存在 " + list.size() + " 个匹配，无法消歧: " + value);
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
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }
}
