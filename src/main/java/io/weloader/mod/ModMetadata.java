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
    private final String description;
    private final String contributors;
    private final ModSide side;
    private final Map<String, String> depends;
    private final Map<String, String> optionalDepends;
    private final Map<String, String> dependencyOrdering;
    private final String modLoader;
    private final String loaderVersion;
    private final List<String> entrypointClasses;
    private final Map<ModSide, List<String>> entrypointsBySide;
    private final List<EntrypointRef> entrypointRefs;
    private final Map<ModSide, List<EntrypointRef>> entrypointRefsBySide;

    private ModMetadata(Builder b) {
        this.source = b.source;
        this.id = b.id;
        this.name = b.name;
        this.version = b.version;
        this.authors = b.authors;
        this.description = b.description;
        this.contributors = b.contributors;
        this.side = b.side;
        this.depends = Collections.unmodifiableMap(new LinkedHashMap<>(b.depends));
        this.optionalDepends = Collections.unmodifiableMap(new LinkedHashMap<>(b.optionalDepends));
        this.dependencyOrdering = Collections.unmodifiableMap(new LinkedHashMap<>(b.dependencyOrdering));
        this.modLoader = b.modLoader;
        this.loaderVersion = b.loaderVersion;
        this.entrypointRefs = Collections.unmodifiableList(new ArrayList<>(b.entrypointRefs));
        this.entrypointRefsBySide = Collections.unmodifiableMap(new LinkedHashMap<>(b.entrypointRefsBySide));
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
     * @return 模组描述（可选字段，缺省为空串）
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return 贡献者列表（字符串形式，可选字段，缺省为空串）
     */
    public String getContributors() {
        return contributors;
    }

    /**
     * @return 运行侧别
     */
    public ModSide getSide() {
        return side;
    }

    /**
     * @return 必需依赖表：模组 id → 版本范围串（"*" 表示任意版本）
     */
    public Map<String, String> getDepends() {
        return depends;
    }

    /**
     * @return 可选依赖表：模组 id → 版本范围串；仅记录，不参与依赖阻断与排序
     */
    public Map<String, String> getOptionalDepends() {
        return optionalDepends;
    }

    /**
     * @return 依赖排序提示表：依赖模组 id → 排序提示（BEFORE / AFTER / NONE），缺省为 NONE；不可变视图
     */
    public Map<String, String> getDependencyOrdering() {
        return dependencyOrdering;
    }

    /**
     * @return 目标加载器名（NeoForge {@code modLoader}，缺省为空串）
     */
    public String getModLoader() {
        return modLoader;
    }

    /**
     * @return 加载器版本范围（NeoForge {@code loaderVersion}，缺省为空串）
     */
    public String getLoaderVersion() {
        return loaderVersion;
    }

    /**
     * @return 入口类全限定名列表（主入口）
     */
    public List<String> getEntrypointClasses() {
        return entrypointClasses;
    }

    /**
     * @return 按侧别分组的入口类列表（保留入口类型与类名的对应关系）
     */
    public Map<ModSide, List<String>> getEntrypointsBySide() {
        return entrypointsBySide;
    }

    /**
     * @return 主入口引用列表（含适配器与原始值）
     */
    public List<EntrypointRef> getEntrypointRefs() {
        return entrypointRefs;
    }

    /**
     * @return 按侧别分组的入口引用列表
     */
    public Map<ModSide, List<EntrypointRef>> getEntrypointRefsBySide() {
        return entrypointRefsBySide;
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
        private String description = "";
        private String contributors = "";
        private ModSide side = ModSide.MAIN;
        private final Map<String, String> depends = new LinkedHashMap<>();
        private final Map<String, String> optionalDepends = new LinkedHashMap<>();
        private final Map<String, String> dependencyOrdering = new LinkedHashMap<>();
        private String modLoader = "";
        private String loaderVersion = "";
        private final List<String> entrypointClasses = new ArrayList<>();
        private final Map<ModSide, List<String>> entrypointsBySide = new LinkedHashMap<>();
        private final List<EntrypointRef> entrypointRefs = new ArrayList<>();
        private final Map<ModSide, List<EntrypointRef>> entrypointRefsBySide = new LinkedHashMap<>();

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
         * @param description 模组描述
         * @return 构建器自身
         */
        public Builder description(String description) {
            this.description = description == null ? "" : description;
            return this;
        }

        /**
         * @param contributors 贡献者（逗号拼接字符串）
         * @return 构建器自身
         */
        public Builder contributors(String contributors) {
            this.contributors = contributors == null ? "" : contributors;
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
         * 添加必需依赖。
         *
         * @param depId 依赖模组 id
         * @param range 版本范围串
         * @return 构建器自身
         */
        public Builder depend(String depId, String range) {
            this.depends.put(depId, range == null ? "*" : range);
            return this;
        }

        /**
         * 添加可选依赖（仅记录，不阻断加载、不参与排序）。
         *
         * @param depId 依赖模组 id
         * @param range 版本范围串
         * @return 构建器自身
         */
        public Builder optionalDepend(String depId, String range) {
            this.optionalDepends.put(depId, range == null ? "*" : range);
            return this;
        }

        /**
         * 添加必需依赖的排序提示。
         *
         * @param depId    依赖模组 id
         * @param ordering 排序提示（BEFORE / AFTER / NONE）；空值或缺省记为 NONE
         * @return 构建器自身
         */
        public Builder dependOrdering(String depId, String ordering) {
            this.dependencyOrdering.put(depId, normalizeOrdering(ordering));
            return this;
        }

        /**
         * 添加可选依赖的排序提示。
         *
         * @param depId    依赖模组 id
         * @param ordering 排序提示（BEFORE / AFTER / NONE）；空值或缺省记为 NONE
         * @return 构建器自身
         */
        public Builder optionalDependOrdering(String depId, String ordering) {
            this.dependencyOrdering.put(depId, normalizeOrdering(ordering));
            return this;
        }

        private static String normalizeOrdering(String ordering) {
            return (ordering == null || ordering.isBlank()) ? "NONE" : ordering;
        }

        /**
         * @param modLoader 目标加载器名
         * @return 构建器自身
         */
        public Builder modLoader(String modLoader) {
            this.modLoader = modLoader == null ? "" : modLoader;
            return this;
        }

        /**
         * @param loaderVersion 加载器版本范围
         * @return 构建器自身
         */
        public Builder loaderVersion(String loaderVersion) {
            this.loaderVersion = loaderVersion == null ? "" : loaderVersion;
            return this;
        }

        /**
         * 添加主入口类。
         *
         * @param className 全限定类名
         * @return 构建器自身
         */
        public Builder entrypoint(String className) {
            return entrypoint(EntrypointRef.java(className));
        }

        /**
         * 添加主入口引用。
         *
         * @param ref 入口引用
         * @return 构建器自身
         */
        public Builder entrypoint(EntrypointRef ref) {
            this.entrypointRefs.add(ref);
            this.entrypointClasses.add(ref.getTargetClass());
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
            return entrypoint(side, EntrypointRef.java(className));
        }

        /**
         * 按侧别添加入口引用。
         *
         * @param side 侧别
         * @param ref  入口引用
         * @return 构建器自身
         */
        public Builder entrypoint(ModSide side, EntrypointRef ref) {
            this.entrypointRefsBySide.computeIfAbsent(side, k -> new ArrayList<>()).add(ref);
            this.entrypointsBySide.computeIfAbsent(side, k -> new ArrayList<>()).add(ref.getTargetClass());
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
