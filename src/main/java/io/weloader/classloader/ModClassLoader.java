package io.weloader.classloader;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 模组类加载器：从自有 URL 读取原始字节，依次套用挂载的转换器链后定义类。
 *
 * <p>转换器按挂载顺序组成 {@link ClassByteTransformerChain}；首个挂载的是
 * Access Widener 加宽器，其后是 weave 注入管线与有效性门禁。</p>
 */
public class ModClassLoader extends URLClassLoader {

    private final String modId;
    private final List<ClassByteTransformer> transformerChain = new ArrayList<>();

    /**
     * @param modId   模组 id（加载器命名空间）
     * @param urls    模组自有资源 URL
     * @param parent  父类加载器
     */
    public ModClassLoader(String modId, URL[] urls, ClassLoader parent) {
        super("mod-" + modId, urls, parent);
        this.modId = modId;
    }

    /**
     * @return 模组 id
     */
    public String getModId() {
        return modId;
    }

    /**
     * 兼容旧接缝：一次性挂载单个转换器。若链上已有转换器则保持现状、返回 false，
     * 不覆盖既有挂载。新代码优先使用 {@link #addTransformer(ClassByteTransformer)}。
     *
     * @param transformer 转换器；null 忽略
     * @return 是否挂载成功
     */
    public synchronized boolean setTransformer(ClassByteTransformer transformer) {
        if (transformer == null) {
            return false;
        }
        if (!transformerChain.isEmpty()) {
            return false;
        }
        transformerChain.add(transformer);
        return true;
    }

    /**
     * 追加一个转换器到链尾（保持既有挂载与挂载顺序）。
     *
     * @param transformer 转换器；null 忽略
     */
    public synchronized void addTransformer(ClassByteTransformer transformer) {
        if (transformer != null) {
            transformerChain.add(transformer);
        }
    }

    /**
     * @return 链上首个转换器；链为空时返回 {@code null}（兼容旧调用）
     */
    public synchronized ClassByteTransformer getTransformer() {
        return transformerChain.isEmpty() ? null : transformerChain.get(0);
    }

    /**
     * @return 当前转换器链的复合视图（链为空时返回 IDENTITY 等价物）
     */
    public synchronized ClassByteTransformerChain getTransformerChain() {
        return new ClassByteTransformerChain(new ArrayList<>(transformerChain));
    }

    /**
     * @return 链内转换器不可变列表（按挂载顺序）
     */
    public synchronized List<ClassByteTransformer> getTransformers() {
        return Collections.unmodifiableList(new ArrayList<>(transformerChain));
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        String internalName = name.replace('.', '/');
        byte[] original = readOwnResource(internalName);
        ClassByteTransformerChain chain = getTransformerChain();
        byte[] definition = chain.transform(internalName, original, this);
        if (definition == null) {
            throw new ClassFormatError("字节转换器返回 null: " + name);
        }
        return defineClass(name, definition, 0, definition.length);
    }

    /**
     * 读取自有资源中的原始 class 字节（未经转换）。
     *
     * @param internalName 内部类名（斜杠分隔）
     * @return 原始 class 字节
     * @throws ClassNotFoundException 资源不存在
     */
    public byte[] readOwnResource(String internalName) throws ClassNotFoundException {
        String resource = internalName + ".class";
        URL url = findResource(resource);
        if (url == null) {
            throw new ClassNotFoundException(resource);
        }
        try (InputStream in = url.openStream()) {
            if (in == null) {
                throw new ClassNotFoundException(resource);
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new ClassNotFoundException(resource, e);
        }
    }

    /**
     * @param name 二进制类名
     * @return 加载后的类
     * @throws ClassNotFoundException 解析失败
     */
    public Class<?> findModClass(String name) throws ClassNotFoundException {
        return findClass(name);
    }
}
