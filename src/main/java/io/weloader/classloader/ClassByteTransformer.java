package io.weloader.classloader;

/**
 * 类字节转换接缝：在模组类被 {@link ModClassLoader} 定义之前介入原始 class 字节。
 *
 * <p>1.1 起 weave 注入层适配器把管线（TransformPipeline）与有效性门禁
 * （ValidityGate）包装成本接口实现，挂载到模组加载器；1.0 未挂载时直通。</p>
 *
 * <p>实现约定：</p>
 * <ul>
 *   <li>输入 {@code original} 不得被原地修改；需要改动时返回新字节数组；</li>
 *   <li>无绑定/不转换时返回与输入等价的字节（直通）；</li>
 *   <li>转换失败或门禁未通过应抛出运行时异常，由加载主线按注入器隔离规则记录。</li>
 * </ul>
 */
@FunctionalInterface
public interface ClassByteTransformer {

    /**
     * 直通实现：原样返回输入字节，不做任何转换。
     */
    ClassByteTransformer IDENTITY = (internalName, original, loader) -> original;

    /**
     * 转换目标类字节。
     *
     * @param internalName JVM 内部名（斜杠分隔，如 {@code com/example/Target}）
     * @param original     原始 class 字节
     * @param loader       定义该类的模组加载器（上下文引用）
     * @return 转换后的字节；直通时返回原字节
     */
    byte[] transform(String internalName, byte[] original, ClassLoader loader);
}
