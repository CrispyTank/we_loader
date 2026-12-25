package io.weloader.classloader;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;

/**
 * 模组隔离类加载器。
 *
 * <p>每个模组持有一个实例，父加载器为加载器核心类加载器：
 * 核心 API（{@code io.weloader.api.*}）通过父委派对模组可见；
 * 模组自身类从本加载器的 URL 路径查找，模组之间默认不可见，避免类冲突。</p>
 *
 * <p>1.1 起支持挂载一个 {@link ClassByteTransformer}：父委派与模组间隔离语义不变，
 * 仅在 {@link #findClass(String)} 阶段对本加载器自有字节做转换介入。</p>
 */
public class ModClassLoader extends URLClassLoader {

    private final String modId;
    private volatile ClassByteTransformer transformer;

    /**
     * 构造模组类加载器。
     *
     * @param modId  模组 id（仅用于日志与排障）
     * @param urls   模组 jar / 目录 URL
     * @param parent 核心类加载器
     */
    public ModClassLoader(String modId, URL[] urls, ClassLoader parent) {
        super("mod-" + modId, urls, parent);
        this.modId = modId;
    }

    /**
     * @return 关联模组 id
     */
    public String getModId() {
        return modId;
    }

    /**
     * 挂载字节转换器（一次性设置，null 安全）。
     *
     * <p>首次非空挂载返回 {@code true}；重复设置或传入 null 时保持已有转换器不变，
     * 返回 {@code false}。</p>
     *
     * @param transformer 字节转换器
     * @return 是否本次挂载成功
     */
    public boolean setTransformer(ClassByteTransformer transformer) {
        if (transformer == null) {
            return false;
        }
        synchronized (this) {
            if (this.transformer != null) {
                return false;
            }
            this.transformer = transformer;
            return true;
        }
    }

    /**
     * @return 当前挂载的转换器，未挂载返回 null
     */
    public ClassByteTransformer getTransformer() {
        return transformer;
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        String internalName = name.replace('.', '/');
        byte[] original = readOwnResource(internalName);
        ClassByteTransformer t = transformer;
        byte[] definition = original;
        if (t != null) {
            definition = t.transform(internalName, original, this);
            if (definition == null) {
                throw new ClassFormatError("字节转换器返回 null: " + name);
            }
        }
        return defineClass(name, definition, 0, definition.length);
    }

    /**
     * 仅从本加载器自有 URL 路径读取 class 字节（不走父委派资源）。
     * 公开给注入层适配器作为 {@code ClassBytesSource} 的底层取字节实现。
     *
     * @param internalName JVM 内部名
     * @return class 字节
     * @throws ClassNotFoundException 自有路径下找不到资源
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
     * 仅从本加载器路径查找类（绕过父委派），用于模组自有类的隔离校验。
     *
     * @param name 全限定类名
     * @return 类对象
     * @throws ClassNotFoundException 本路径下找不到
     */
    public Class<?> findModClass(String name) throws ClassNotFoundException {
        return findClass(name);
    }
}
