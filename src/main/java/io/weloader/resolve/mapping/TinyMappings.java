package io.weloader.resolve.mapping;

import java.util.HashMap;
import java.util.Map;

/**
 * Fabric intermediary tiny v2 映射的内存模型：official(obf) ↔ intermediary 双向查询。
 *
 * <p>本类型只持有解析后的文本映射，不加载真实 MC 映射 blob；类/字段/方法均按内部名
 * 与 JVM 描述符区分，同名重载方法与同名字段靠描述符隔离。未命中时查询方法返回
 * {@code null}，由调用方区分“未命中”与“映射到空名”。</p>
 *
 * <p>字段/方法条目按所属类归属；反查（intermediary → obf）时先把 intermediary 内部名
 * 的所属类解析为 obf 内部名，再在该类作用域内按描述符+名称定位。</p>
 */
public final class TinyMappings {

    private final Map<String, String> classOfficialToIntermediary = new HashMap<>();
    private final Map<String, String> classIntermediaryToOfficial = new HashMap<>();

    private final Map<String, String> fieldOfficialToIntermediary = new HashMap<>();
    private final Map<String, String> fieldIntermediaryToOfficial = new HashMap<>();
    private final Map<String, String> methodOfficialToIntermediary = new HashMap<>();
    private final Map<String, String> methodIntermediaryToOfficial = new HashMap<>();

    /** 构造空模型，由 {@link TinyV2Parser} 填充。 */
    public TinyMappings() {
    }

    // ------------------------------------------------------------------
    // 写入（解析器内部使用）
    // ------------------------------------------------------------------

    void putClass(String official, String intermediary) {
        classOfficialToIntermediary.put(official, intermediary);
        classIntermediaryToOfficial.put(intermediary, official);
    }

    /**
     * 登记字段条目。
     *
     * @param ownerOfficial 归属类 obf 内部名
     * @param descriptor    字段描述符，按 tiny v2 惯例为 intermediary 命名空间
     *                      （引用 {@code net/minecraft/class_<n>}）；查询键与此保持一致
     * @param official      obf 字段名
     * @param intermediary  intermediary 字段名
     */
    void putField(String ownerOfficial, String descriptor, String official, String intermediary) {
        fieldOfficialToIntermediary.put(fieldKey(ownerOfficial, descriptor, official), intermediary);
        fieldIntermediaryToOfficial.put(fieldKey(ownerOfficial, descriptor, intermediary), official);
    }

    /**
     * 登记方法条目。
     *
     * @param ownerOfficial 归属类 obf 内部名
     * @param descriptor    方法描述符，intermediary 命名空间（同 {@link #putField}）
     * @param official      obf 方法名
     * @param intermediary  intermediary 方法名
     */
    void putMethod(String ownerOfficial, String descriptor, String official, String intermediary) {
        methodOfficialToIntermediary.put(fieldKey(ownerOfficial, descriptor, official), intermediary);
        methodIntermediaryToOfficial.put(fieldKey(ownerOfficial, descriptor, intermediary), official);
    }

    // ------------------------------------------------------------------
    // 类查询
    // ------------------------------------------------------------------

    /**
     * @param official 类 obf 内部名
     * @return 对应 intermediary 内部名；未命中返回 {@code null}
     */
    public String classToIntermediary(String official) {
        return classOfficialToIntermediary.get(official);
    }

    /**
     * @param intermediary 类 intermediary 内部名
     * @return 对应 obf 内部名；未命中返回 {@code null}
     */
    public String classToOfficial(String intermediary) {
        return classIntermediaryToOfficial.get(intermediary);
    }

    // ------------------------------------------------------------------
    // 字段查询
    // ------------------------------------------------------------------

    /**
     * 按 obf 归属类、描述符与 obf 字段名查 intermediary 名。
     *
     * @param ownerOfficial  归属类 obf 内部名
     * @param descriptor     字段描述符
     * @param officialName   obf 字段名
     * @return intermediary 字段名；未命中返回 {@code null}
     */
    public String fieldToIntermediary(String ownerOfficial, String descriptor, String officialName) {
        return fieldOfficialToIntermediary.get(fieldKey(ownerOfficial, descriptor, officialName));
    }

    /**
     * 按 intermediary 归属类、描述符与 intermediary 字段名查 obf 名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor        字段描述符
     * @param intermediaryName  intermediary 字段名
     * @return obf 字段名；未命中返回 {@code null}
     */
    public String fieldToOfficial(String ownerIntermediary, String descriptor, String intermediaryName) {
        String ownerOfficial = classIntermediaryToOfficial.get(ownerIntermediary);
        if (ownerOfficial == null) {
            return null;
        }
        return fieldIntermediaryToOfficial.get(fieldKey(ownerOfficial, descriptor, intermediaryName));
    }

    // ------------------------------------------------------------------
    // 方法查询
    // ------------------------------------------------------------------

    /**
     * 按 obf 归属类、描述符与 obf 方法名查 intermediary 名。
     *
     * @param ownerOfficial  归属类 obf 内部名
     * @param descriptor      方法描述符
     * @param officialName    obf 方法名
     * @return intermediary 方法名；未命中返回 {@code null}
     */
    public String methodToIntermediary(String ownerOfficial, String descriptor, String officialName) {
        return methodOfficialToIntermediary.get(fieldKey(ownerOfficial, descriptor, officialName));
    }

    /**
     * 按 intermediary 归属类、描述符与 intermediary 方法名查 obf 名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor         方法描述符
     * @param intermediaryName   intermediary 方法名
     * @return obf 方法名；未命中返回 {@code null}
     */
    public String methodToOfficial(String ownerIntermediary, String descriptor, String intermediaryName) {
        String ownerOfficial = classIntermediaryToOfficial.get(ownerIntermediary);
        if (ownerOfficial == null) {
            return null;
        }
        return methodIntermediaryToOfficial.get(fieldKey(ownerOfficial, descriptor, intermediaryName));
    }

    // ------------------------------------------------------------------
    // 规模与快照
    // ------------------------------------------------------------------

    /** @return 已登记类条目数 */
    public int classCount() {
        return classOfficialToIntermediary.size();
    }

    /** @return 已登记字段条目数 */
    public int fieldCount() {
        return fieldOfficialToIntermediary.size();
    }

    /** @return 已登记方法条目数 */
    public int methodCount() {
        return methodOfficialToIntermediary.size();
    }

    private static String fieldKey(String owner, String descriptor, String name) {
        return owner + "" + descriptor + "" + name;
    }

    /** @return 不可变空模型占位（供无映射场景） */
    public static TinyMappings empty() {
        return new TinyMappings();
    }
}
