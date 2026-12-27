package net.fabricmc.fabric.api.util;

import java.util.Objects;

/**
 * 命名空间+路径资源标识门面。对应上游 {@code net.minecraft.util.Identifier}，
 * 本层不引用任何 MC 类型，以字符串命名空间/路径表达接缝标识。
 *
 * <p>BLOCKED-on-real-MC：真实 MC 注册表解析、标签归属、比较语义在无头环境未验证。</p>
 */
public final class Identifier {
    private final String namespace;
    private final String path;

    /**
     * 解析形如 {@code "namespace:path"} 的标识；缺省命名空间为 {@code minecraft}。
     *
     * @param value 标识字符串
     */
    public Identifier(String value) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Identifier 不能为空");
        }
        int colon = value.indexOf(':');
        if (colon >= 0) {
            this.namespace = value.substring(0, colon);
            this.path = value.substring(colon + 1);
        } else {
            this.namespace = "minecraft";
            this.path = value;
        }
    }

    /**
     * 构造标识。
     *
     * @param namespace 命名空间
     * @param path      路径
     */
    public Identifier(String namespace, String path) {
        this.namespace = namespace == null || namespace.isEmpty() ? "minecraft" : namespace;
        this.path = path;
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

    /**
     * @return {@code namespace:path} 形式字符串
     */
    @Override
    public String toString() {
        return namespace + ':' + path;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Identifier that)) {
            return false;
        }
        return Objects.equals(namespace, that.namespace) && Objects.equals(path, that.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, path);
    }
}
