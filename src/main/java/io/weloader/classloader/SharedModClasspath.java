package io.weloader.classloader;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Fabric 模组聚合共享类路径：收集全部 Fabric 模组主 jar 与嵌套 jar 的 URL，提供一个
 * 跨模组共享的兜底委派加载器。
 *
 * <p>背景：Fabric 原生 Knot 单加载器共享模组类路径；本加载器按模组隔离后，A 模组引用 B 模组
 * 的类时，A 的 per-mod 加载器自有 URL 不含 B 的 jar，父链又是 MC 链，中间缺一层聚合路径，
 * 导致跨模组 {@link ClassNotFoundException}。本组件在 per-mod 加载器与 MC 父链之间补这一层。</p>
 *
 * <p>边界：</p>
 * <ul>
 *   <li>仅 Fabric 模组注册进共享集合；NEOFORGE / WE 保持按模组隔离，不进入本路径；</li>
 *   <li>共享加载器 parent 为 MC 链（{@code ModLoader.class.getClassLoader()}），定义跨模组类时
 *       套用共享的 AW 加宽器 + 映射重写转换器（复用 ModLoader 既有实例，不另造第二套）；
 *       weave 注入管线 / 有效性门禁仍按模组挂载在 per-mod 加载器链上，不在共享路径重复；</li>
 *   <li>跨模组类由共享加载器定义，per-mod 加载器不重复 define；重复 URL 去重；</li>
 *   <li>共享加载器读取 / 定义异常按既有粒度向上抛，由加载主线隔离留痕，不在本组件吞掉。</li>
 * </ul>
 */
public final class SharedModClasspath {

    private final ClassLoader mcParent;
    private final List<ClassByteTransformer> sharedTransformers;
    private final Set<URL> urls = new LinkedHashSet<>();
    private volatile SharedLoader loader;

    /**
     * @param mcParent           MC 链父加载器（共享 loader 的 parent）
     * @param sharedTransformers 定义跨模组类前套用的共享转换器链（AW + 映射重写）；null 视为直通
     */
    public SharedModClasspath(ClassLoader mcParent, List<ClassByteTransformer> sharedTransformers) {
        this.mcParent = mcParent;
        this.sharedTransformers = sharedTransformers == null ? List.of() : List.copyOf(sharedTransformers);
    }

    /**
     * 登记一个模组 jar / 嵌套 jar URL；重复 URL 去重；null 忽略。
     *
     * @param url 资源 URL
     */
    public synchronized void addUrl(URL url) {
        if (url == null) {
            return;
        }
        urls.add(url);
        SharedLoader existing = loader;
        if (existing != null) {
            existing.registerUrl(url);
        }
    }

    /**
     * 按资源名在共享 URL 集合中查找。
     *
     * @param resource 资源路径（如 {@code com/example/Foo.class}）
     * @return 命中 URL，不存在返回 null
     */
    public synchronized URL findResource(String resource) {
        return ensureLoader().findResource(resource);
    }

    /**
     * 读取共享集合中的原始 class 字节（未经转换）。
     *
     * @param internalName 内部类名（斜杠分隔）
     * @return 原始 class 字节
     * @throws ClassNotFoundException 资源不存在
     */
    public synchronized byte[] readResource(String internalName) throws ClassNotFoundException {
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
     * 经共享加载器加载类。
     *
     * @param name 二进制类名
     * @return 加载后的类
     * @throws ClassNotFoundException 共享集合与 MC 父链均未命中
     */
    public Class<?> loadClass(String name) throws ClassNotFoundException {
        return ensureLoader().loadClass(name);
    }

    /**
     * @return 共享加载器作为 {@link ClassLoader} 暴露（供门禁 / 父委派接缝回链取字节）
     */
    public synchronized ClassLoader asClassLoader() {
        return ensureLoader();
    }

    /**
     * 关闭共享加载器并释放句柄；失败仅忽略，不向上抛。
     */
    public synchronized void close() {
        SharedLoader existing = loader;
        if (existing != null) {
            try {
                existing.close();
            } catch (IOException ignored) {
                // 句柄释放失败忽略
            }
        }
    }

    private synchronized SharedLoader ensureLoader() {
        if (loader == null) {
            loader = new SharedLoader(urls.toArray(new URL[0]), mcParent, sharedTransformers);
        }
        return loader;
    }

    /**
     * 共享聚合加载器：parent-first（MC 链先委派），自有 {@link #findClass} 仅在父链未命中时
     * 由 JVM 回调；自有类字节先过共享转换器链再 defineClass。
     */
    private static final class SharedLoader extends URLClassLoader {

        private final ClassByteTransformerChain chain;

        private SharedLoader(URL[] urls, ClassLoader parent, List<ClassByteTransformer> transformers) {
            super("shared-mod-classpath", urls, parent);
            this.chain = new ClassByteTransformerChain(transformers);
        }

        /** 暴露 {@link URLClassLoader#addURL} 供外部聚合组件追加 URL。 */
        void registerUrl(URL url) {
            addURL(url);
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            String internal = name.replace('.', '/');
            byte[] original = readOwnResource(internal);
            byte[] definition = chain.transform(internal, original, this);
            if (definition == null) {
                throw new ClassFormatError("共享转换器返回 null: " + name);
            }
            return defineClass(name, definition, 0, definition.length);
        }

        private byte[] readOwnResource(String internal) throws ClassNotFoundException {
            String resource = internal + ".class";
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
    }
}
