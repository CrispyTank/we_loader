package io.weloader.core.resource;

import java.util.Set;

/**
 * 模组资源访问抽象：统一 jar 包与展开目录两种形态的读取接口。
 */
public interface ResourceAccessor {

    /**
     * 枚举全部资源路径。
     *
     * @return 资源路径集合
     */
    Set<String> entries();

    /**
     * 判断资源是否存在。
     *
     * @param path 资源路径
     * @return 存在返回 true
     */
    boolean exists(String path);

    /**
     * 读取资源字节内容。
     *
     * @param path 资源路径
     * @return 字节数组
     * @throws java.io.IOException 读取失败
     */
    byte[] read(String path) throws java.io.IOException;
}
