package io.weloader.core.compat;

import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 反射边界翻译收口：事件总线扫描、入口实例化、成员引用与 Mixin 绑定等反射触点，
 * 统一经本辅助把 intermediary 类型内部名 / 二进制名 / JVM 描述符换算到 obf；
 * 反射枚举触发的链接期类型解析失败（{@link LinkageError} / {@link ClassNotFoundException}）
 * 按既有异常隔离语义跳过，不中断整个模组扫描。
 *
 * <p>边界：本辅助只做文本层名字翻译与反射枚举隔离。真实 MC 类的字节改写、注入点在真实
 * 方法体内的定位与回调求值属 BLOCKED-on-real-MC，离线环境不触及、不伪造。</p>
 *
 * <p>未命中 / 非 intermediary 名（{@code com/example/...}、{@code java/*}、门面包）
 * 一律恒等保留，不做误译。</p>
 */
public final class ReflectionMapping {

    private ReflectionMapping() {
    }

    private static MappingRegistry registry() {
        return MappingRegistry.getInstance();
    }

    /**
     * intermediary 内部名 → obf 内部名；非 intermediary / 未命中恒等保留。
     *
     * @param internal 斜杠分隔内部名
     * @return obf 内部名或原名
     */
    public static String translateInternal(String internal) {
        return registry().translateInternalName(internal);
    }

    /**
     * 翻译 JVM 字段 / 方法描述符内引用的 intermediary 类名；其余字符原样保留。
     *
     * @param descriptor 字段或方法描述符
     * @return 翻译后的描述符文本或原文
     */
    public static String translateDescriptor(String descriptor) {
        return registry().translateDescriptor(descriptor);
    }

    /**
     * 二进制点分类名翻译；非 intermediary / 未命中恒等保留。
     *
     * @param binaryName 点分二进制类名
     * @return 翻译后的二进制名或原名
     */
    public static String translateBinary(String binaryName) {
        return registry().resolveBinaryClassName(binaryName);
    }

    /**
     * @param name 类名（点分或斜杠形式）
     * @return 是否为 intermediary MC 类名形态
     */
    public static boolean isIntermediary(String name) {
        return registry().isIntermediaryName(name);
    }

    /**
     * 方法名经 resolver 门面按 owner / descriptor 查 obf 方法名；未命中保留原名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor        方法描述符
     * @param intermediaryName  intermediary 方法名
     * @return obf 方法名或原名
     */
    public static String methodName(String ownerIntermediary, String descriptor, String intermediaryName) {
        if (intermediaryName == null) {
            return null;
        }
        String resolved = registry().methodIntermediaryToObf(ownerIntermediary, descriptor, intermediaryName);
        return resolved == null ? intermediaryName : resolved;
    }

    /**
     * 字段名经 resolver 门面按 owner / descriptor 查 obf 字段名；未命中保留原名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor        字段描述符
     * @param intermediaryName  intermediary 字段名
     * @return obf 字段名或原名
     */
    public static String fieldName(String ownerIntermediary, String descriptor, String intermediaryName) {
        if (intermediaryName == null) {
            return null;
        }
        String resolved = registry().fieldIntermediaryToObf(ownerIntermediary, descriptor, intermediaryName);
        return resolved == null ? intermediaryName : resolved;
    }

    // ------------------------------------------------------------------
    // 反射枚举隔离：native 枚举方法 / 构造器 / 字段时会 eagerly 解析形参、返回值与
    // 字段类型；某条 intermediary 类型链接失败（NCDFE / CNFE / 链接错误）不得炸掉
    // 整个模组的总线扫描或入口解析。
    // ------------------------------------------------------------------

    /**
     * 安全枚举声明方法；枚举期链接失败记录告警并返回空数组，交由上层继续扫描。
     *
     * @param type 目标类
     * @return 声明方法数组（枚举失败时为空数组）
     */
    public static Method[] safeMethods(Class<?> type) {
        try {
            return type.getDeclaredMethods();
        } catch (Throwable t) {
            Log.warn("反射枚举方法失败，已跳过该类: " + type.getName() + "，原因: " + t.getMessage());
            return new Method[0];
        }
    }

    /**
     * 安全枚举声明构造器；枚举期链接失败记录告警并返回空数组。
     *
     * @param type 目标类
     * @return 声明构造器数组（枚举失败时为空数组）
     */
    public static Constructor<?>[] safeConstructors(Class<?> type) {
        try {
            return type.getDeclaredConstructors();
        } catch (Throwable t) {
            Log.warn("反射枚举构造器失败，已跳过该类: " + type.getName() + "，原因: " + t.getMessage());
            return new Constructor<?>[0];
        }
    }

    /**
     * 安全枚举声明字段；枚举期链接失败记录告警并返回空数组。
     *
     * @param type 目标类
     * @return 声明字段数组（枚举失败时为空数组）
     */
    public static Field[] safeFields(Class<?> type) {
        try {
            return type.getDeclaredFields();
        } catch (Throwable t) {
            Log.warn("反射枚举字段失败，已跳过该类: " + type.getName() + "，原因: " + t.getMessage());
            return new Field[0];
        }
    }
}
