package io.weloader.inject.profile;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 单个游戏版本的混淆名描述：语义键 → 混淆名（类 / 字段 / 方法）。
 *
 * <p>不可变；未收录的键返回 {@code null}，调用方必须做 null 判空并降级，不允许抛到 MC 主线程。</p>
 */
public final class VersionProfile {

    private final String gameVersion;
    private final boolean supported;
    private final Map<String, String> classes;
    private final Map<String, String> fields;
    private final Map<String, String> methods;

    private VersionProfile(String gameVersion, boolean supported,
                           Map<String, String> classes, Map<String, String> fields,
                           Map<String, String> methods) {
        this.gameVersion = gameVersion;
        this.supported = supported;
        this.classes = classes;
        this.fields = fields;
        this.methods = methods;
    }

    /** @return 该 profile 对应的游戏版本字符串 */
    public String gameVersion() {
        return gameVersion;
    }

    /** @return 是否存在可用映射描述；false 时调用方应走 no-op 降级路径 */
    public boolean supported() {
        return supported;
    }

    /** @return 语义键对应的混淆类名；未收录返回 {@code null} */
    public String cls(String key) {
        return classes.get(key);
    }

    /** @return 语义键对应的混淆字段名；未收录返回 {@code null} */
    public String fld(String key) {
        return fields.get(key);
    }

    /** @return 语义键对应的混淆方法名；未收录返回 {@code null} */
    public String mtd(String key) {
        return methods.get(key);
    }

    /** 未支持版本的空描述：所有键返回 {@code null}，标记 {@code supported=false}。 */
    public static VersionProfile unsupported(String gameVersion) {
        return new VersionProfile(gameVersion == null ? "unknown" : gameVersion, false,
                Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap());
    }

    /** 描述层构造器。 */
    public static Builder builder(String gameVersion) {
        return new Builder(gameVersion);
    }

    /** 可变构造器。 */
    public static final class Builder {
        private final String gameVersion;
        private final Map<String, String> classes = new HashMap<>();
        private final Map<String, String> fields = new HashMap<>();
        private final Map<String, String> methods = new HashMap<>();

        private Builder(String gameVersion) {
            this.gameVersion = gameVersion;
        }

        public Builder cls(String key, String obf) {
            classes.put(key, obf);
            return this;
        }

        public Builder fld(String key, String obf) {
            fields.put(key, obf);
            return this;
        }

        public Builder mtd(String key, String obf) {
            methods.put(key, obf);
            return this;
        }

        public VersionProfile build() {
            return new VersionProfile(gameVersion, true,
                    Collections.unmodifiableMap(classes),
                    Collections.unmodifiableMap(fields),
                    Collections.unmodifiableMap(methods));
        }
    }
}
