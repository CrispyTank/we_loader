package io.weloader.ui;

/**
 * 模组视图只读记录：供内置 MOD 菜单与内存探针展示，不暴露加载器内部状态。
 *
 * <p>字段均为展示用快照；空值/空白在模型层已归一为 {@code "—"}。</p>
 */
public final class ModViewEntry {

    private final String id;
    private final String name;
    private final String version;
    private final String authors;
    private final String description;
    private final String sourceLabel;
    private final String iconPath;

    /**
     * @param id          模组 id
     * @param name        显示名
     * @param version     版本号
     * @param authors     作者
     * @param description 简介
     * @param sourceLabel 来源加载器标签
     * @param iconPath    图标资源路径；缺省回落加载器内置默认图标
     */
    public ModViewEntry(String id, String name, String version, String authors,
                        String description, String sourceLabel, String iconPath) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.authors = authors;
        this.description = description;
        this.sourceLabel = sourceLabel;
        this.iconPath = iconPath;
    }

    /**
     * @return 模组 id
     */
    public String getId() {
        return id;
    }

    /**
     * @return 显示名
     */
    public String getName() {
        return name;
    }

    /**
     * @return 版本号
     */
    public String getVersion() {
        return version;
    }

    /**
     * @return 作者
     */
    public String getAuthors() {
        return authors;
    }

    /**
     * @return 简介
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return 来源加载器标签
     */
    public String getSourceLabel() {
        return sourceLabel;
    }

    /**
     * @return 图标资源路径；缺省为加载器内置默认图标
     */
    public String getIconPath() {
        return iconPath;
    }
}
