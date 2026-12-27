package io.weloader.core.compat.fabric;

import net.fabricmc.loader.api.ModOrigin;

import java.nio.file.Path;
import java.util.List;

/**
 * Fabric 模组来源门面实现。
 */
public final class FabricOrigin implements ModOrigin {

    private final Kind kind;
    private final List<Path> paths;
    private final String parentModId;
    private final String parentSubLocation;

    /**
     * @param kind              来源类型
     * @param paths             根路径列表
     * @param parentModId       父模组 id（非嵌套为 null）
     * @param parentSubLocation 父模组内子位置（非嵌套为 null）
     */
    public FabricOrigin(Kind kind, List<Path> paths, String parentModId, String parentSubLocation) {
        this.kind = kind == null ? Kind.UNKNOWN : kind;
        this.paths = paths == null ? List.of() : List.copyOf(paths);
        this.parentModId = parentModId;
        this.parentSubLocation = parentSubLocation;
    }

    @Override
    public Kind getKind() {
        return kind;
    }

    @Override
    public List<Path> getPaths() {
        return paths;
    }

    @Override
    public String getParentModId() {
        return parentModId;
    }

    @Override
    public String getParentSubLocation() {
        return parentSubLocation;
    }
}
