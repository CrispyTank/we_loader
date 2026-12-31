package net.neoforged.neoforgespi.language;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforgespi.locating.ForgeFeature;


import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 模组信息门面。对应上游 {@code net.neoforged.neoforgespi.language.IModInfo}。
 *
 * <p>自研兼容实现：maven 版本类型（{@code ArtifactVersion}/{@code VersionRange}）与
 * 特性绑定（{@code ForgeFeature.Bound}）未在本地建模，以 {@code Object}/{@code List<?>}
 * 占位，待复核。</p>
 */
public interface IModInfo {

    /** 未约束版本区间占位。 */
    Object UNBOUNDED = null;

    /**
     * @return 所属文件信息
     */
    IModFileInfo getOwningFile();

    /**
     * @return 语言适配器
     */
    IModLanguageLoader getLoader();

    /**
     * @return 模组 id
     */
    String getModId();

    /**
     * @return 显示名
     */
    String getDisplayName();

    /**
     * @return 描述
     */
    String getDescription();

    /**
     * @return 版本（maven ArtifactVersion 占位）
     */
    Object getVersion();

    /**
     * @return 依赖列表
     */
    List<? extends ModVersion> getDependencies();

    /**
     * @return 绑定的特性列表
     */
    List<ForgeFeature.Bound> getForgeFeatures();

    /**
     * @return 命名空间
     */
    String getNamespace();

    /**
     * @return 模组自定义属性表
     */
    Map<String, Object> getModProperties();

    /**
     * @return 更新日志 URL
     */
    Optional<URL> getUpdateURL();

    /**
     * @return 模组主页 URL
     */
    Optional<URL> getModURL();

    /**
     * @return 图标文件路径
     */
    Optional<String> getLogoFile();

    /**
     * @return 图标是否模糊缩放
     */
    boolean getLogoBlur();

    /**
     * @return 配置节点
     */
    IConfigurable getConfig();

    /** 依赖排序。 */
    enum Ordering {
        /** 先于被依赖模组。 */
        BEFORE,
        /** 后于被依赖模组。 */
        AFTER,
        /** 无排序约束。 */
        NONE
    }

    /** 依赖侧别。 */
    enum DependencySide {
        /** 客户端。 */
        CLIENT(Dist.CLIENT),
        /** 专用服务端。 */
        SERVER(Dist.DEDICATED_SERVER),
        /** 双侧。 */
        BOTH;

        private final Dist dist;

        DependencySide() {
            this.dist = null;
        }

        DependencySide(Dist dist) {
            this.dist = dist;
        }

        /**
         * @param side 环境侧别
         * @return 是否包含该侧别
         */
        public boolean isContained(Dist side) {
            return this == BOTH || this.dist == side;
        }

        /**
         * @return 当前环境是否匹配该侧别（当前环境判定待复核）
         */
        public boolean isCorrectSide() {
            return this == BOTH;
        }
    }

    /** 依赖类型。 */
    enum DependencyType {
        /** 必需。 */
        REQUIRED,
        /** 可选。 */
        OPTIONAL,
        /** 不兼容：目标存在则阻止加载。 */
        INCOMPATIBLE,
        /** 不推荐：目标存在时告警。 */
        DISCOURAGED
    }

    /**
     * 依赖版本记录。
     *
     * <p>1.20.1 上游成员：{@code getModId}/{@code getVersionRange}/{@code isMandatory}/
     * {@code getOrdering}/{@code getSide}/{@code setOwner}/{@code getOwner}/
     * {@code getReferralURL}。下列 {@code getType}/{@code getReason} 在 1.20.1 上游
     * 不存在，属 1.21 依赖模型概念，保留为兼容占位并标注待复核。</p>
     */
    interface ModVersion {

        /**
         * @return 被依赖模组 id
         */
        String getModId();

        /**
         * @return 版本区间（maven VersionRange 占位）
         */
        Object getVersionRange();

        /**
         * @return 是否必需（上游 1.20.1 {@code isMandatory}）
         */
        boolean isMandatory();

        /**
         * @return 排序约束
         */
        Ordering getOrdering();

        /**
         * @return 依赖侧别
         */
        DependencySide getSide();

        /**
         * @param owner 所属模组信息
         */
        void setOwner(IModInfo owner);

        /**
         * @return 所属模组信息
         */
        IModInfo getOwner();

        /**
         * @return 引荐 URL
         */
        Optional<URL> getReferralURL();

        /**
         * 待复核：1.20.1 上游无此成员（1.21 依赖类型概念），兼容占位保留。
         *
         * @return 依赖类型（占位）
         */
        DependencyType getType();

        /**
         * 待复核：1.20.1 上游无此成员（1.21 依赖原因概念），兼容占位保留。
         *
         * @return 依赖原因（占位）
         */
        Optional<String> getReason();
    }
}
