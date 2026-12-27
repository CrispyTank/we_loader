package net.fabricmc.loader.api;

import java.nio.file.Path;
import java.util.List;

/**
 * 模组加载来源。对应 Fabric Loader API {@code net.fabricmc.loader.api.ModOrigin}。
 */
public interface ModOrigin {

    /** 来源类型。 */
    enum Kind {
        /** 普通目录/JAR 路径。 */
        PATH,
        /** 嵌套于其他模组 JAR 内。 */
        NESTED,
        /** 未知来源。 */
        UNKNOWN
    }

    /**
     * @return 来源类型
     */
    Kind getKind();

    /**
     * @return 模组根路径列表（可为虚拟 FileSystem 路径）
     */
    List<Path> getPaths();

    /**
     * @return 嵌套父模组 id；非嵌套返回 null
     */
    String getParentModId();

    /**
     * @return 父模组内的子位置；非嵌套返回 null
     */
    String getParentSubLocation();
}
