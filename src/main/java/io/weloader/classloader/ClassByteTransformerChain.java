package io.weloader.classloader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 顺序字节码转换器链：按挂载顺序依次套用各 {@link ClassByteTransformer}。
 *
 * <p>管线顺序约定（见 {@code WeaveAdapter} / {@code ModLoader} 挂载处注释）：
 * 1. Access Widener 先做访问符加宽（accessible/extendable/mutable）；
 * 2. 再交由 weave 注入管线做 Mixin/钩子转换；
 * 3. 最后由 weave 有效性门禁校验转换结果。
 * 之所以 AW 排在 weave 之前，是因为加宽只调整访问标志、不改变类结构；
 * 若先做 weave 转换再放宽访问符，访客在已被改写的常量池/方法表上二次扫描，
 * 命中面与标志语义都会变得不确定。</p>
 *
 * <p>链内任一转换器返回 {@code null} 视为直通上一步字节；空链等价于 IDENTITY。</p>
 */
public final class ClassByteTransformerChain implements ClassByteTransformer {

    private final List<ClassByteTransformer> transformers;

    /**
     * @param transformers 按套用顺序排列的转换器；null 元素跳过
     */
    public ClassByteTransformerChain(List<ClassByteTransformer> transformers) {
        this.transformers = new ArrayList<>();
        if (transformers != null) {
            for (ClassByteTransformer t : transformers) {
                if (t != null) {
                    this.transformers.add(t);
                }
            }
        }
    }

    @Override
    public byte[] transform(String internalName, byte[] original, ClassLoader loader) {
        byte[] current = original;
        for (ClassByteTransformer t : transformers) {
            byte[] next = t.transform(internalName, current, loader);
            if (next != null) {
                current = next;
            }
        }
        return current;
    }

    /**
     * @return 链内转换器不可变列表（按挂载顺序）
     */
    public List<ClassByteTransformer> getTransformers() {
        return Collections.unmodifiableList(new ArrayList<>(transformers));
    }

    /**
     * @return 链是否为空
     */
    public boolean isEmpty() {
        return transformers.isEmpty();
    }
}
