package net.neoforged.neoforge.registries;

import java.util.Objects;

/**
 * 命名空间资源位置壳。对应上游 {@code ResourceLocation}。
 *
 * <p>B1 纯对象模型：持有 namespace + path；真实 MC 注册表解析为 B2（BLOCKED-on-real-MC）。</p>
 */
public final class ResourceLocation {

    private final String namespace;
    private final String path;

    /**
     * @param namespace 命名空间
     * @param path      路径
     */
    public ResourceLocation(String namespace, String path) {
        this.namespace = namespace == null || namespace.isBlank() ? "minecraft" : namespace;
        this.path = path == null ? "" : path;
    }

    /**
     * 按 {@code namespace:path} 串解析。
     *
     * @param location 位置串
     * @return 资源位置
     */
    public static ResourceLocation parse(String location) {
        if (location == null) {
            return new ResourceLocation("minecraft", "");
        }
        int idx = location.indexOf(':');
        if (idx < 0) {
            return new ResourceLocation("minecraft", location);
        }
        return new ResourceLocation(location.substring(0, idx), location.substring(idx + 1));
    }

    /**
     * @return 命名空间
     */
    public String getNamespace() {
        return namespace;
    }

    /**
     * @return 路径
     */
    public String getPath() {
        return path;
    }

    @Override
    public String toString() {
        return namespace + ':' + path;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ResourceLocation that)) {
            return false;
        }
        return namespace.equals(that.namespace) && path.equals(that.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, path);
    }
}
