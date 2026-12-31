package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 模组元数据兼容门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.metadata.ModMetadata}。
 *
 * <p>自研兼容实现，字段由加载器内部 {@link io.weloader.mod.ModMetadata} 支撑；
 * 未在门面暴露的字段（语言适配器声明等）见支持矩阵缺口清单。</p>
 */
public interface ModMetadata {

    /**
     * @return 模组 id
     */
    String getId();

    /**
     * @return 模组显示名
     */
    String getName();

    /**
     * @return 版本门面
     */
    Version getVersion();

    /**
     * @return 作者列表（含联系方式）
     */
    List<Person> getAuthors();

    /**
     * @return 模组描述
     */
    String getDescription();

    /**
     * @return 贡献者列表（含联系方式）
     */
    List<Person> getContributors();

    /**
     * @return 模组类型标记（{@code fabric}/{@code builtin} 等），缺省空串
     */
    default String getType() {
        return "";
    }

    /**
     * @return 别名 id 列表
     */
    default Collection<String> getProvides() {
        return Collections.emptyList();
    }

    /**
     * @return 适用环境；缺省通用
     */
    default ModEnvironment getEnvironment() {
        return ModEnvironment.UNIVERSAL;
    }

    /**
     * @return 全量依赖条目（含类型区分）
     */
    default Collection<ModDependency> getDependencies() {
        return Collections.emptyList();
    }

    /**
     * @return 必需依赖 id 列表（{@link ModDependency.Kind#DEPENDS}）
     * @deprecated 上游已标记 deprecated，保留兼容；新代码用 {@link #getDependencies()}
     */
    @Deprecated
    default List<String> getDepends() {
        return filterIds(ModDependency.Kind.DEPENDS);
    }

    /**
     * @return 推荐依赖 id 列表（{@link ModDependency.Kind#RECOMMENDS}）
     * @deprecated 上游已标记 deprecated
     */
    @Deprecated
    default List<String> getRecommends() {
        return filterIds(ModDependency.Kind.RECOMMENDS);
    }

    /**
     * @return 建议依赖 id 列表（{@link ModDependency.Kind#SUGGESTS}）
     * @deprecated 上游已标记 deprecated
     */
    @Deprecated
    default List<String> getSuggests() {
        return filterIds(ModDependency.Kind.SUGGESTS);
    }

    /**
     * @return 冲突依赖 id 列表（{@link ModDependency.Kind#CONFLICTS}）
     * @deprecated 上游已标记 deprecated
     */
    @Deprecated
    default List<String> getConflicts() {
        return filterIds(ModDependency.Kind.CONFLICTS);
    }

    /**
     * @return 破坏依赖 id 列表（{@link ModDependency.Kind#BREAKS}）
     * @deprecated 上游已标记 deprecated
     */
    @Deprecated
    default List<String> getBreaks() {
        return filterIds(ModDependency.Kind.BREAKS);
    }

    /**
     * @return 联系方式信息
     */
    default ContactInformation getContact() {
        return ContactInformation.EMPTY;
    }

    /**
     * @return 许可证列表
     */
    default List<String> getLicense() {
        return Collections.emptyList();
    }

    /**
     * 按偏好尺寸取图标路径。
     *
     * @param size 偏好尺寸（壳内不按尺寸挑选，返回唯一声明图标）
     * @return 图标相对路径，缺失返回空
     */
    default Optional<String> getIconPath(int size) {
        return Optional.empty();
    }

    /**
     * @param key 自定义键
     * @return 是否含自定义值
     */
    default boolean containsCustomValue(String key) {
        return key != null && getCustomValues().containsKey(key);
    }

    /**
     * @param key 自定义键
     * @return 自定义值，缺失返回 null
     */
    default CustomValue getCustomValue(String key) {
        CustomValue value = getCustomValues().get(key);
        return value == null ? null : value;
    }

    /**
     * @return 不可变自定义值表
     */
    default Map<String, CustomValue> getCustomValues() {
        return Collections.emptyMap();
    }

    /**
     * @param key 自定义键
     * @return 是否含自定义值
     * @deprecated 上游已弃用（无法暴露 GSON 原始类型），保留兼容；新代码用 {@link #containsCustomValue(String)}
     */
    @Deprecated
    default boolean containsCustomElement(String key) {
        return containsCustomValue(key);
    }

    private List<String> filterIds(ModDependency.Kind kind) {
        List<String> ids = new ArrayList<>();
        for (ModDependency dep : getDependencies()) {
            if (dep.getKind() == kind) {
                ids.add(dep.getModId());
            }
        }
        return ids;
    }
}
