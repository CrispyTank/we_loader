package io.weloader.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private final Map<String, String> dependencySides;
    private final String modLoader;
    private final String loaderVersion;
    private final List<String> entrypointClasses;
    private final Map<ModSide, List<String>> entrypointsBySide;
    private final List<EntrypointRef> entrypointRefs;
    private final Map<ModSide, List<EntrypointRef>> entrypointRefsBySide;
    private final String type;
    private final List<String> provides;
    private final String environment;
    private final Map<String, String> contact;
    private final List<String> license;
    private final String iconPath;
    private final Map<String, Object> customValues;
    private final Map<String, String> languageAdapters;
    private final Map<String, String> suggests;
    private final Map<String, String> conflicts;
    private final Map<String, String> breaks;
    private final String credits;
    private final String updateJsonUrl;
    private final String issueTrackerUrl;
    private final List<String> mixins;
    private final List<String> accessTransformers;
    private final String accessWidener;
    private final List<String> featureFlags;
    private final List<String> enumExtensions;
    private final List<String> nestedJars;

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
        this.dependencySides = Collections.unmodifiableMap(new LinkedHashMap<>(b.dependencySides));
        this.modLoader = b.modLoader;
        this.loaderVersion = b.loaderVersion;
        this.entrypointRefs = Collections.unmodifiableList(new ArrayList<>(b.entrypointRefs));
        this.entrypointRefsBySide = Collections.unmodifiableMap(new LinkedHashMap<>(b.entrypointRefsBySide));
        this.entrypointClasses = Collections.unmodifiableList(new ArrayList<>(b.entrypointClasses));
        this.entrypointsBySide = Collections.unmodifiableMap(new LinkedHashMap<>(b.entrypointsBySide));
        this.type = b.type;
        this.provides = Collections.unmodifiableList(new ArrayList<>(b.provides));
        this.environment = b.environment;
        this.contact = Collections.unmodifiableMap(new LinkedHashMap<>(b.contact));
        this.license = Collections.unmodifiableList(new ArrayList<>(b.license));
        this.iconPath = b.iconPath;
        this.customValues = Collections.unmodifiableMap(new LinkedHashMap<>(b.customValues));
        this.languageAdapters = Collections.unmodifiableMap(new LinkedHashMap<>(b.languageAdapters));
        this.suggests = Collections.unmodifiableMap(new LinkedHashMap<>(b.suggests));
        this.conflicts = Collections.unmodifiableMap(new LinkedHashMap<>(b.conflicts));
        this.breaks = Collections.unmodifiableMap(new LinkedHashMap<>(b.breaks));
        this.credits = b.credits;
        this.updateJsonUrl = b.updateJsonUrl;
        this.issueTrackerUrl = b.issueTrackerUrl;
        this.mixins = Collections.unmodifiableList(new ArrayList<>(b.mixins));
        this.accessTransformers = Collections.unmodifiableList(new ArrayList<>(b.accessTransformers));
        this.accessWidener = b.accessWidener == null ? "" : b.accessWidener;
        this.featureFlags = Collections.unmodifiableList(new ArrayList<>(b.featureFlags));
        this.enumExtensions = Collections.unmodifiableList(new ArrayList<>(b.enumExtensions));
        this.nestedJars = Collections.unmodifiableList(new ArrayList<>(b.nestedJars));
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
     * @return 依赖侧别表：依赖模组 id → 侧别（BOTH/CLIENT/SERVER，缺省 BOTH）；不可变视图
     */
    public Map<String, String> getDependencySides() {
        return dependencySides;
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

    /**
     * @return 模组类型标记（{@code fabric}/{@code builtin} 等），缺省空串
     */
    public String getType() {
        return type == null ? "" : type;
    }

    /**
     * @return 别名 id 列表
     */
    public List<String> getProvides() {
        return provides;
    }

    /**
     * @return 原始环境声明串（{@code client}/{@code server}/{@code *} 等），缺省空串
     */
    public String getEnvironment() {
        return environment == null ? "" : environment;
    }

    /**
     * @return 联系方式键值表
     */
    public Map<String, String> getContact() {
        return contact;
    }

    /**
     * @return 许可证列表
     */
    public List<String> getLicense() {
        return license;
    }

    /**
     * @return 图标相对路径；缺省 null
     */
    public String getIconPath() {
        return iconPath;
    }

    /**
     * @return 自定义元数据原始值表
     */
    public Map<String, Object> getCustomValues() {
        return customValues;
    }

    /**
     * @return 语言适配器声明：适配器名 → 实现类 FQN
     */
    public Map<String, String> getLanguageAdapters() {
        return languageAdapters;
    }

    /**
     * @return 建议依赖表：id → 版本范围
     */
    public Map<String, String> getSuggests() {
        return suggests;
    }

    /**
     * @return 冲突依赖表：id → 版本范围
     */
    public Map<String, String> getConflicts() {
        return conflicts;
    }

    /**
     * @return 破坏依赖表：id → 版本范围
     */
    public Map<String, String> getBreaks() {
        return breaks;
    }

    /**
     * @return 致谢/贡献者补充（NeoForge {@code credits}），缺省空串
     */
    public String getCredits() {
        return credits == null ? "" : credits;
    }

    /**
     * @return 更新检查 JSON 地址；缺省空串
     */
    public String getUpdateJsonUrl() {
        return updateJsonUrl == null ? "" : updateJsonUrl;
    }

    /**
     * @return 问题跟踪地址；缺省空串
     */
    public String getIssueTrackerUrl() {
        return issueTrackerUrl == null ? "" : issueTrackerUrl;
    }

    /**
     * @return Mixin 配置文件列表
     */
    public List<String> getMixins() {
        return mixins;
    }

    /**
     * @return 访问转换配置文件列表
     */
    public List<String> getAccessTransformers() {
        return accessTransformers;
    }

    /**
     * @return 访问加宽（Access Widener）资源在模组 jar 内的相对路径；缺省为空串表示无 AW 资源
     */
    public String getAccessWidener() {
        return accessWidener;
    }

    /**
     * @return 特性旗标列表
     */
    public List<String> getFeatureFlags() {
        return featureFlags;
    }

    /**
     * @return 枚举扩展列表
     */
    public List<String> getEnumExtensions() {
        return enumExtensions;
    }

    /**
     * @return 嵌套 jar 在模组 jar 内的相对路径列表（如 {@code META-INF/jars/xxx.jar}）；不可变视图，缺省空表
     */
    public List<String> getNestedJars() {
        return nestedJars;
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
        private final Map<String, String> dependencySides = new LinkedHashMap<>();
        private String modLoader = "";
        private String loaderVersion = "";
        private final List<String> entrypointClasses = new ArrayList<>();
        private final Map<ModSide, List<String>> entrypointsBySide = new LinkedHashMap<>();
        private final List<EntrypointRef> entrypointRefs = new ArrayList<>();
        private final Map<ModSide, List<EntrypointRef>> entrypointRefsBySide = new LinkedHashMap<>();
        private String type = "";
        private final List<String> provides = new ArrayList<>();
        private String environment = "";
        private final Map<String, String> contact = new LinkedHashMap<>();
        private final List<String> license = new ArrayList<>();
        private String iconPath;
        private final Map<String, Object> customValues = new LinkedHashMap<>();
        private final Map<String, String> languageAdapters = new LinkedHashMap<>();
        private final Map<String, String> suggests = new LinkedHashMap<>();
        private final Map<String, String> conflicts = new LinkedHashMap<>();
        private final Map<String, String> breaks = new LinkedHashMap<>();
        private String credits = "";
        private String updateJsonUrl = "";
        private String issueTrackerUrl = "";
        private final List<String> mixins = new ArrayList<>();
        private final List<String> accessTransformers = new ArrayList<>();
        private String accessWidener = "";
        private final List<String> featureFlags = new ArrayList<>();
        private final List<String> enumExtensions = new ArrayList<>();
        private final List<String> nestedJars = new ArrayList<>();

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
         * 添加依赖侧别（BOTH/CLIENT/SERVER，缺省 BOTH）。
         *
         * @param depId 依赖模组 id
         * @param side  侧别声明
         * @return 构建器自身
         */
        public Builder dependSide(String depId, String side) {
            this.dependencySides.put(depId, normalizeSide(side));
            return this;
        }

        private static String normalizeSide(String side) {
            if (side == null || side.isBlank()) {
                return "BOTH";
            }
            String normalized = side.trim().toUpperCase();
            return switch (normalized) {
                case "CLIENT", "SERVER" -> normalized;
                default -> "BOTH";
            };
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
         * @param type 模组类型标记
         * @return 构建器自身
         */
        public Builder type(String type) {
            this.type = type == null ? "" : type;
            return this;
        }

        /**
         * @param provide 别名 id
         * @return 构建器自身
         */
        public Builder provide(String provide) {
            if (provide != null && !provide.isBlank()) {
                this.provides.add(provide);
            }
            return this;
        }

        /**
         * @param environment 原始环境声明串
         * @return 构建器自身
         */
        public Builder environment(String environment) {
            this.environment = environment == null ? "" : environment;
            return this;
        }

        /**
         * @param key   联系键
         * @param value 联系值
         * @return 构建器自身
         */
        public Builder contact(String key, String value) {
            if (key != null && value != null) {
                this.contact.put(key, value);
            }
            return this;
        }

        /**
         * @param license 许可证名
         * @return 构建器自身
         */
        public Builder license(String license) {
            if (license != null && !license.isBlank()) {
                this.license.add(license);
            }
            return this;
        }

        /**
         * @param iconPath 图标相对路径
         * @return 构建器自身
         */
        public Builder iconPath(String iconPath) {
            this.iconPath = iconPath;
            return this;
        }

        /**
         * @param key   自定义键
         * @param value 自定义原始值
         * @return 构建器自身
         */
        public Builder customValue(String key, Object value) {
            if (key != null) {
                this.customValues.put(key, value);
            }
            return this;
        }

        /**
         * @param adapter 适配器名
         * @param clazz   适配器实现类 FQN
         * @return 构建器自身
         */
        public Builder languageAdapter(String adapter, String clazz) {
            if (adapter != null && clazz != null) {
                this.languageAdapters.put(adapter, clazz);
            }
            return this;
        }

        /**
         * 添加建议依赖。
         *
         * @param depId 依赖 id
         * @param range 版本范围
         * @return 构建器自身
         */
        public Builder suggest(String depId, String range) {
            this.suggests.put(depId, range == null ? "*" : range);
            return this;
        }

        /**
         * 添加冲突依赖。
         *
         * @param depId 依赖 id
         * @param range 版本范围
         * @return 构建器自身
         */
        public Builder conflict(String depId, String range) {
            this.conflicts.put(depId, range == null ? "*" : range);
            return this;
        }

        /**
         * 添加破坏依赖。
         *
         * @param depId 依赖 id
         * @param range 版本范围
         * @return 构建器自身
         */
        public Builder breakDependency(String depId, String range) {
            this.breaks.put(depId, range == null ? "*" : range);
            return this;
        }

        /**
         * @param credits 致谢
         * @return 构建器自身
         */
        public Builder credits(String credits) {
            this.credits = credits == null ? "" : credits;
            return this;
        }

        /**
         * @param updateJsonUrl 更新检查地址
         * @return 构建器自身
         */
        public Builder updateJsonUrl(String updateJsonUrl) {
            this.updateJsonUrl = updateJsonUrl == null ? "" : updateJsonUrl;
            return this;
        }

        /**
         * @param issueTrackerUrl 问题跟踪地址
         * @return 构建器自身
         */
        public Builder issueTrackerUrl(String issueTrackerUrl) {
            this.issueTrackerUrl = issueTrackerUrl == null ? "" : issueTrackerUrl;
            return this;
        }

        /**
         * @param mixin Mixin 配置文件
         * @return 构建器自身
         */
        public Builder mixin(String mixin) {
            if (mixin != null && !mixin.isBlank()) {
                this.mixins.add(mixin);
            }
            return this;
        }

        /**
         * @param at 访问转换配置文件
         * @return 构建器自身
         */
        public Builder accessTransformer(String at) {
            if (at != null && !at.isBlank()) {
                this.accessTransformers.add(at);
            }
            return this;
        }

        /**
         * @param accessWidener 访问加宽资源在模组 jar 内的相对路径
         * @return 构建器自身
         */
        public Builder accessWidener(String accessWidener) {
            if (accessWidener != null && !accessWidener.isBlank()) {
                this.accessWidener = accessWidener.trim();
            }
            return this;
        }
        public Builder featureFlag(String flag) {
            if (flag != null && !flag.isBlank()) {
                this.featureFlags.add(flag);
            }
            return this;
        }

        /**
         * @param extension 枚举扩展
         * @return 构建器自身
         */
        public Builder enumExtension(String extension) {
            if (extension != null && !extension.isBlank()) {
                this.enumExtensions.add(extension);
            }
            return this;
        }

        /**
         * 添加一个嵌套 jar 在模组 jar 内的相对路径（如 {@code META-INF/jars/xxx.jar}）。
         *
         * @param nestedJar 嵌套 jar 相对路径；空白忽略
         * @return 构建器自身
         */
        public Builder nestedJar(String nestedJar) {
            if (nestedJar != null && !nestedJar.isBlank()) {
                this.nestedJars.add(nestedJar.trim());
            }
            return this;
        }

        /**
         * 构建不可元数据。
         *
         * @return 元数据实例
         */
        public ModMetadata build() {
            return new ModMetadata(this);
        }
    }
}
