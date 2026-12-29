package io.weloader.mod;

import java.util.Objects;

/**
 * 入口点引用：保留适配器类型、入口键（kind）与原始值。
 *
 * <p>Fabric {@code entrypoints} 数组条目支持两种形态：</p>
 * <ul>
 *   <li>字符串：{@code "com.example.Mod"}，默认 {@code java} 适配器；</li>
 *   <li>对象：{@code {"adapter": "kotlin", "value": "com.example.Mod"}}</li>
 * </ul>
 *
 * <p>{@code kind} 为原始入口键（{@code main}/{@code client}/{@code server}/
 * {@code preLaunch} 或 {@code modmenu} 等自定义键）；未知键也登记保留，
 * 不在解析阶段因键名不在已知列表而丢弃。</p>
 *
 * <p>value 取值形态：类名、Kotlin `object` 单例、companion 对象，或
 * {@code 目标类::成员} 的静态方法/字段引用（顶层函数引用对应 {@code 文件Kt::函数}）。</p>
 */
public final class EntrypointRef {

    /** 默认 Java 适配器。 */
    public static final String ADAPTER_JAVA = "java";
    /** Kotlin 适配器（Fabric Language Kotlin）。 */
    public static final String ADAPTER_KOTLIN = "kotlin";

    private final String adapter;
    private final String kind;
    private final String value;

    private EntrypointRef(String adapter, String kind, String value) {
        this.adapter = (adapter == null || adapter.isBlank()) ? ADAPTER_JAVA : adapter;
        this.kind = kind == null ? "" : kind;
        this.value = value == null ? "" : value;
    }

    /**
     * @param value 入口类名或引用
     * @return Java 适配器引用（kind 缺省 main）
     */
    public static EntrypointRef java(String value) {
        return new EntrypointRef(ADAPTER_JAVA, "main", value);
    }

    /**
     * @param kind  入口键
     * @param value 入口类名或引用
     * @return Java 适配器引用
     */
    public static EntrypointRef java(String kind, String value) {
        return new EntrypointRef(ADAPTER_JAVA, kind, value);
    }

    /**
     * @param adapter 适配器名
     * @param value   入口类名或引用
     * @return 入口引用（kind 缺省 main）
     */
    public static EntrypointRef of(String adapter, String value) {
        return new EntrypointRef(adapter, "main", value);
    }

    /**
     * @param adapter 适配器名
     * @param kind    入口键
     * @param value   入口类名或引用
     * @return 入口引用
     */
    public static EntrypointRef of(String adapter, String kind, String value) {
        return new EntrypointRef(adapter, kind, value);
    }

    /**
     * @return 适配器名（{@code java} / {@code kotlin}）
     */
    public String getAdapter() {
        return adapter;
    }

    /**
     * @return 原始入口键（{@code main}/{@code client}/{@code server}/自定义键等）
     */
    public String getKind() {
        return kind;
    }

    /**
     * @return 原始入口值
     */
    public String getValue() {
        return value;
    }

    /**
     * @return 是否 Kotlin 适配器
     */
    public boolean isKotlin() {
        return ADAPTER_KOTLIN.equalsIgnoreCase(adapter);
    }

    /**
     * @return 引用中 {@code ::} 之前的目标类名；无引用形式返回原值
     */
    public String getTargetClass() {
        int idx = value.indexOf("::");
        return idx < 0 ? value : value.substring(0, idx);
    }

    /**
     * @return 引用中 {@code ::} 之后的成员名；无引用形式返回 null
     */
    public String getMember() {
        int idx = value.indexOf("::");
        return idx < 0 ? null : value.substring(idx + 2);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EntrypointRef other)) {
            return false;
        }
        return Objects.equals(adapter, other.adapter)
                && Objects.equals(kind, other.kind)
                && Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(adapter, kind, value);
    }

    @Override
    public String toString() {
        return "EntrypointRef{adapter=" + adapter + ", kind=" + kind + ", value=" + value + "}";
    }
}
