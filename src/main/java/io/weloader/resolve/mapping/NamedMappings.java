package io.weloader.resolve.mapping;

import java.util.HashMap;
import java.util.Map;

/**
 * Mojang 官方映射（client-mappings.txt）内存模型：obf 内部名 ↔ named FQN 双向查询。
 *
 * <p>三向联接以 obf 内部名为唯一键：named 包名与 intermediary FQN 拼写可能不同（例：
 * Screen named 为 {@code net.minecraft.client.gui.screens.Screen}，intermediary 为
 * {@code net/minecraft/class_437}），绝不能用 FQN 字符串直接匹配 named↔intermediary，
 * 必须经 obf 中转。本模型只持有解析后的文本映射，不加载真实 MC 映射 blob；未命中查询返回
 * {@code null}，由调用方区分“未命中”与“映射到空名”。</p>
 *
 * <p>成员（字段 / 方法）表为尽力提取：按所属 obf 类作用域登记 obf 成员名 → named 成员名；
 * 描述符类型名到 JVM 描述符的换算属 C 类缺口，本轮不接入成员名翻译链路，仅留痕可查。</p>
 */
public final class NamedMappings {

    private final Map<String, String> classObfToNamed = new HashMap<>();
    private final Map<String, String> classNamedToObf = new HashMap<>();

    private final Map<String, String> fieldObfToNamed = new HashMap<>();
    private final Map<String, String> methodObfToNamed = new HashMap<>();

    /** 构造空模型，由 {@link MojangClientMappingsParser} 填充。 */
    public NamedMappings() {
    }

    // ------------------------------------------------------------------
    // 写入（解析器内部使用）
    // ------------------------------------------------------------------

    void putClass(String obf, String named) {
        if (obf == null || named == null) {
            return;
        }
        classObfToNamed.put(obf, named);
        classNamedToObf.put(named, obf);
    }

    void putField(String ownerObf, String rawSignature, String obfName, String namedName) {
        if (ownerObf == null || obfName == null || namedName == null) {
            return;
        }
        fieldObfToNamed.put(memberKey(ownerObf, rawSignature, obfName), namedName);
    }

    void putMethod(String ownerObf, String rawSignature, String obfName, String namedName) {
        if (ownerObf == null || obfName == null || namedName == null) {
            return;
        }
        methodObfToNamed.put(memberKey(ownerObf, rawSignature, obfName), namedName);
    }

    // ------------------------------------------------------------------
    // 类查询
    // ------------------------------------------------------------------

    /**
     * obf 内部名 → named FQN（点分）。
     *
     * @param obf 类 obf 内部名
     * @return named FQN；未命中返回 {@code null}
     */
    public String classToNamed(String obf) {
        return classObfToNamed.get(obf);
    }

    /**
     * named FQN → obf 内部名。
     *
     * @param named 类 named FQN（点分）
     * @return obf 内部名；未命中返回 {@code null}
     */
    public String classToObf(String named) {
        return classNamedToObf.get(named);
    }

    // ------------------------------------------------------------------
    // 成员查询（尽力提取，当前不接入翻译链路）
    // ------------------------------------------------------------------

    /**
     * 字段 obf 名 → named 名（按所属类与原始签名作用域）。
     *
     * @param ownerObf     归属类 obf 内部名
     * @param rawSignature 原始签名文本（类型 / 描述符占位）
     * @param obfName      obf 字段名
     * @return named 字段名；未命中返回 {@code null}
     */
    public String fieldToNamed(String ownerObf, String rawSignature, String obfName) {
        return fieldObfToNamed.get(memberKey(ownerObf, rawSignature, obfName));
    }

    /**
     * 方法 obf 名 → named 名（按所属类与原始签名作用域）。
     *
     * @param ownerObf     归属类 obf 内部名
     * @param rawSignature 原始签名文本（返回类型 / 描述符占位）
     * @param obfName      obf 方法名
     * @return named 方法名；未命中返回 {@code null}
     */
    public String methodToNamed(String ownerObf, String rawSignature, String obfName) {
        return methodObfToNamed.get(memberKey(ownerObf, rawSignature, obfName));
    }

    // ------------------------------------------------------------------
    // 规模
    // ------------------------------------------------------------------

    /** @return 已登记类条目数 */
    public int classCount() {
        return classObfToNamed.size();
    }

    /** @return 已登记字段条目数 */
    public int fieldCount() {
        return fieldObfToNamed.size();
    }

    /** @return 已登记方法条目数 */
    public int methodCount() {
        return methodObfToNamed.size();
    }

    private static String memberKey(String owner, String signature, String name) {
        return owner + "" + signature + "" + name;
    }

    /** @return 不可变空模型占位（供无映射场景） */
    public static NamedMappings empty() {
        return new NamedMappings();
    }
}
