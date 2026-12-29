package net.neoforged.fml;

/**
 * 扩展点标记接口。对应上游 {@code net.neoforged.fml.IExtensionPoint}。
 *
 * <p>自研兼容实现：空标记，具体扩展点值类型由使用方定义并经
 * {@link ModContainer#registerExtensionPoint(Class, Object)} 登记。</p>
 */
public interface IExtensionPoint {
}
