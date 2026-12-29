package net.fabricmc.loader.api;

import java.util.Collection;
import java.util.Collections;

/**
 * 映射解析辅助门面。对应 Fabric Loader API {@code net.fabricmc.loader.api.MappingResolver}。
 *
 * <p>自研兼容实现：真实 intermediary/official 命名空间映射表与运行时反混淆在无头环境
 * 未取得，故方法返回安全默认值；类名/字段/方法名/描述符均以 {@code String} 表达，
 * 不引用任何 MC 或 remap 内部类型。</p>
 *
 * <p>BLOCKED-on-real-MC：实际命名空间解析、字段/方法描述符匹配需在真实加载器运行时核验。</p>
 */
public interface MappingResolver {

    /**
     * @return 已加载实例中全部可用映射命名空间
     */
    Collection<String> getNamespaces();

    /**
     * @return 运行时当前使用的命名空间
     */
    String getCurrentRuntimeNamespace();

    /**
     * 将类名映射到运行时当前使用的映射。
     *
     * @param namespace 提供类名所属命名空间
     * @param className 二进制类名
     * @return 映射后类名；无映射时返回原 {@code className}
     */
    String mapClassName(String namespace, String className);

    /**
     * 将运行时当前映射下的类名反映射到目标命名空间。
     *
     * @param targetNamespace 反映射目标命名空间
     * @param className 当前运行时映射形式的二进制类名
     * @return 映射后类名；无映射时返回原 {@code className}
     */
    String unmapClassName(String targetNamespace, String className);

    /**
     * 将字段名映射到运行时当前使用的映射。
     *
     * @param namespace 字段名与描述符所属命名空间
     * @param owner     字段所属类的二进制名
     * @param name      字段名
     * @param descriptor 字段描述符
     * @return 映射后字段名；无映射时返回原 {@code name}
     */
    String mapFieldName(String namespace, String owner, String name, String descriptor);

    /**
     * 将方法名映射到运行时当前使用的映射。
     *
     * @param namespace 方法名与描述符所属命名空间
     * @param owner     方法所属类的二进制名
     * @param name      方法名
     * @param descriptor 方法描述符
     * @return 映射后方法名；无映射时返回原 {@code name}
     */
    String mapMethodName(String namespace, String owner, String name, String descriptor);

    /** 空实现：供无头环境安全挂载，返回空集合/原值默认。 */
    MappingResolver EMPTY = new MappingResolver() {
        @Override
        public Collection<String> getNamespaces() {
            return Collections.emptyList();
        }

        @Override
        public String getCurrentRuntimeNamespace() {
            return "intermediary";
        }

        @Override
        public String mapClassName(String namespace, String className) {
            return className;
        }

        @Override
        public String unmapClassName(String targetNamespace, String className) {
            return className;
        }

        @Override
        public String mapFieldName(String namespace, String owner, String name, String descriptor) {
            return name;
        }

        @Override
        public String mapMethodName(String namespace, String owner, String name, String descriptor) {
            return name;
        }
    };
}
