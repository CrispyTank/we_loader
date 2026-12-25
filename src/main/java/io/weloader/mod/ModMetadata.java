package io.weloader.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模组元数据：解析自 we.mod.json / fabric.mod.json / neoforge.mods.toml 或类注解。
 *
 * <p>不可变结构，通过 {@link Builder} 构建。</p>
 */
public final class ModMetadata {

    private final ModSource source;
    private final String id;
    private final String name;
    private final String version;
    private final String authors;
    private final ModSide side;
    private final Map<String, String> depends;
    private final List<String> entrypointClasses;
    private final Map<ModSide, List<String>> entrypointsBySide;

    private ModMetadata(Builder b) {
        this.source = b.source;
        this.id = b.id;
        this.name = b.name;
        this.version = b.version;
        this.authors = b.authors;
        this.side = b.side;
        this.depends = Collections.unmodifiableMap(new LinkedHashMap<>(b.depends));
        this.entrypointClasses = Collections.unmodifiableList(new ArrayList<>(b.entrypointClasses));
        this.entrypointsBySide = Collections.unmodifiableMap(new LinkedHashMap<>(b.entrypointsBySide));
    }

    /**
     * @return 模组来源格式
     */
    public ModSource getSource() {
        return source;
    }

    /**
     * @return 模组 id
     */
    public String getId() {
        return id;
    }

    /**
     * @return 模组显示名
     */
    public String getName() {
        return name;
    }

    /**
     * @return 模组版本
     */
    public String getVersion() {
        return version;
    }

    /**
     * @return 作者列表（字符串形式）
     */
    public String getAuthors() {
        return authors;
    }

    /**
     * @return 运行侧别
     */
    public ModSide getSide() {
        return side;
    }

    /**
     * @return 依赖表：模组 id → 版本范围串（"*" 表示任意版本）
     */
    public Map<String, String> getDepends() {
        return depends;
    }

    /**
     * @return 入口类全限定名列表（主入口）
     */
    public List<String> getEntrypointClasses() {
        return entrypointClasses;
    }

    /**
     * @return 按侧别分组的入口类列表
     */
    public Map<ModSide, List<String>> getEntrypointsBySide() {
        return entrypointsBySide;
    }

    @Override
    public String toString() {
        return "ModMetadata{id=" + id + ", source=" + source + ", version=" + version + ", side=" + side + "}";
    }

    /**
     * 元数据构建器。
     */
    public static final class Builder {

        private ModSource source;
        private String id;
        private String name;
        private String version;
        private String authors;
        private ModSide side = ModSide.MAIN;
        private final Map<String, String> depends = new LinkedHashMap<>();
        private final List<String> entrypointClasses = new ArrayList<>();
        private final Map<ModSide, List<String>> entrypointsBySide = new LinkedHashMap<>();

        /**
         * @param source 来源格式
         * @return 构建器自身
         */
        public Builder source(ModSource source) {
            this.source = source;
            return this;
        }

        /**
         * @param id 模组 id
         * @return 构建器自身
         */
        public Builder id(String id) {
            this.id = id;
            return this;
        }

        /**
         * @param name 显示名
         * @return 构建器自身
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * @param version 版本
         * @return 构建器自身
         */
        public Builder version(String version) {
            this.version = version;
            return this;
        }

        /**
         * @param authors 作者
         * @return 构建器自身
         */
        public Builder authors(String authors) {
            this.authors = authors;
            return this;
        }

        /**
         * @param side 侧别
         * @return 构建器自身
         */
        public Builder side(ModSide side) {
            this.side = side;
            return this;
        }

        /**
         * 添加依赖。
         *
         * @param depId  依赖模组 id
         * @param range  版本范围串
         * @return 构建器自身
         */
        public Builder depend(String depId, String range) {
            this.depends.put(depId, range == null ? "*" : range);
            return this;
        }

        /**
         * 添加主入口类。
         *
         * @param className 全限定类名
         * @return 构建器自身
         */
        public Builder entrypoint(String className) {
            this.entrypointClasses.add(className);
            return this;
        }

        /**
         * 按侧别添加入口类。
         *
         * @param side      侧别
         * @param className 全限定类名
         * @return 构建器自身
         */
        public Builder entrypoint(ModSide side, String className) {
            this.entrypointsBySide.computeIfAbsent(side, k -> new ArrayList<>()).add(className);
            return this;
        }

        /**
         * 构建不可变元数据。
         *
         * @return 元数据实例
         */
        public ModMetadata build() {
            return new ModMetadata(this);
        }
    }
}
