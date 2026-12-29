package net.neoforged.neoforgespi.language;

import java.util.List;
import java.util.Optional;

/**
 * 配置元素查询接口门面。对应上游 {@code net.neoforged.neoforgespi.language.IConfigurable}。
 *
 * <p>自研兼容实现：按键路径取值；底层元数据来源待真实 MC 链路复核。</p>
 */
public interface IConfigurable {

    /**
     * 按键路径取配置元素。
     *
     * @param key 键路径
     * @param <T> 期望类型
     * @return 元素，缺失返回空
     */
    <T> Optional<T> getConfigElement(String... key);

    /**
     * 按键路径取配置子节点列表。
     *
     * @param key 键路径
     * @return 子节点列表
     */
    List<? extends IConfigurable> getConfigList(String... key);
}
