package io.weloader.classloader;

import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;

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
 *
 * <p>父委派翻译：标准父委派先走父加载器与自有资源；两者都未命中且类名是 intermediary
 * MC 形态（{@code net/minecraft/.../class_<数字>}，由 {@link MappingRegistry#isIntermediaryName}
 * 判定）时，经 {@link IntermediaryResolver} 翻译成 obf 内部名再用父加载器加载。翻译未命中
 * 按原 {@link ClassNotFoundException} 抛出；模组自有类（其他包前缀）不参与翻译。</p>
 *
 * <p>C 类缺口：字节码内联的字段 / 方法 intermediary 引用由 JVM 懒解析，本加载器本轮只覆盖
 * 类名委派翻译；成员名反射翻译触点见 {@link io.weloader.core.compat.KotlinEntrypointResolver}，
 * 其余未覆盖触点（事件总线参数类型、Mixin 目标等）仍待后续接线。</p>
 */
public class ModClassLoader extends URLClassLoader {

    private final String modId;
    private final List<ClassByteTransformer> transformerChain = new ArrayList<>();
    private final IntermediaryResolver resolver;
    /** 可选 Fabric 聚合共享类路径；null 时保持隔离旧行为（不破坏既有 harness）。 */
    private SharedModClasspath sharedClasspath;

    /**
     * @param modId   模组 id（加载器命名空间）
     * @param urls    模组自有资源 URL
     * @param parent  父类加载器
     */
    public ModClassLoader(String modId, URL[] urls, ClassLoader parent) {
        this(modId, urls, parent, MappingRegistry.getInstance().resolver());
    }

    /**
     * @param modId    模组 id（加载器命名空间）
     * @param urls     模组自有资源 URL
     * @param parent   父类加载器
     * @param resolver 映射解析器；null 回落注册表单例
     */
    public ModClassLoader(String modId, URL[] urls, ClassLoader parent, IntermediaryResolver resolver) {
        super("mod-" + modId, urls, parent);
        this.modId = modId;
        this.resolver = resolver != null ? resolver : MappingRegistry.getInstance().resolver();
    }

    /**
     * @return 模组 id
     */
    public String getModId() {
        return modId;
    }

    /**
     * 把嵌套 jar 加入自有 URL 搜索路径。委托父类 {@link URLClassLoader#addURL(URL)}
     * （父类方法 protected，子类暴露公共接缝）。
     *
     * @param url 嵌套 jar 的 URL；null 忽略
     */
    public void addNestedJar(URL url) {
        if (url != null) {
            addURL(url);
        }
    }

    /**
     * 绑定 Fabric 聚合共享类路径兜底委派；可空，null 表示保持按模组隔离。
     *
     * @param shared 共享类路径；null 清除
     */
    public void setSharedClasspath(SharedModClasspath shared) {
        this.sharedClasspath = shared;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        MappingRegistry registry = MappingRegistry.getInstance();
        boolean intermediary = resolver != null && registry.isIntermediaryName(name);
        if (intermediary) {
            Log.debug("[LOAD-PROBE] loadClass 输入 " + name + " intermediary=true resolve=" + resolve);
        }

        // 1. 已加载类直接返回。
        Class<?> loaded = findLoadedClass(name);
        if (loaded != null) {
            return loaded;
        }

        // 2. 自有优先：自有资源存在则走自有 findClass（既有 AW/rewrite/weave/门禁链不变）。
        String internal = name.replace('.', '/');
        if (findResource(internal + ".class") != null) {
            return findClass(name);
        }

        // 3. 自有未命中：委派 Fabric 聚合共享类路径（跨模组类由共享加载器定义）。
        if (sharedClasspath != null) {
            try {
                return sharedClasspath.loadClass(name);
            } catch (ClassNotFoundException sharedMiss) {
                // 共享集合也未命中，落到父链 + intermediary 翻译重试。
                Log.debug("[LOAD-PROBE] 共享类路径未命中，回落父链: " + name);
            }
        }

        // 4. 父委派 + intermediary→obf 翻译重试（既有探针逻辑与异常归类保留）。
        return delegateParent(name, resolve, registry, intermediary);
    }

    /**
     * 既有父委派路径：父加载器未命中且类名为 intermediary MC 形态时，翻译成 obf 内部名再用
     * 父加载器加载；翻译未命中按原 {@link ClassNotFoundException} 抛出。
     */
    private Class<?> delegateParent(String name, boolean resolve, MappingRegistry registry,
                                    boolean intermediary) throws ClassNotFoundException {
        try {
            return super.loadClass(name, resolve);
        } catch (ClassNotFoundException original) {
            if (resolver != null && registry.isIntermediaryName(name)) {
                String internal = name.replace('.', '/');
                String obfInternal = resolver.intermediaryToObf(internal);
                if (obfInternal != null) {
                    String obfBinary = obfInternal.replace('/', '.');
                    Log.debug("[LOAD-PROBE] 父委派未命中 intermediary，翻译重试 obf=" + obfBinary);
                    try {
                        Class<?> obfClass = Class.forName(obfBinary, false, getParent());
                        if (obfClass != null) {
                            if (resolve) {
                                resolveClass(obfClass);
                            }
                            Log.debug("[LOAD-PROBE] obf 父加载器命中: " + obfBinary);
                            return obfClass;
                        }
                    } catch (ClassNotFoundException ignored) {
                        Log.debug("[LOAD-PROBE] obf 父加载器仍未命中: " + obfBinary);
                    }
                }
            }
            if (intermediary) {
                Log.debug("[LOAD-PROBE] loadClass 最终未命中: " + name + " ("
                        + original.getClass().getSimpleName() + ": " + original.getMessage() + ")");
            }
            throw original;
        } catch (Throwable t) {
            // 非 ClassNotFound（LinkageError / NoClassDefFound 等）：仅 MC/intermediary 相关名留痕。
            if (intermediary) {
                Log.debug("[LOAD-PROBE] loadClass 异常: " + name + " -> "
                        + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            throw t;
        }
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
        Log.debug("[FIND-PROBE] findClass " + name);

        byte[] original;
        try {
            original = readOwnResource(internalName);
            Log.debug("[FIND-PROBE] 自有资源读取成功: " + internalName + ".class (" + original.length + "B)");
        } catch (ClassNotFoundException missing) {
            Log.debug("[FIND-PROBE] 自有资源缺失: " + internalName + ".class ("
                    + missing.getClass().getSimpleName() + ": " + missing.getMessage() + ")");
            throw missing;
        }

        ClassByteTransformerChain chain = getTransformerChain();
        byte[] definition;
        try {
            definition = chain.transform(internalName, original, this);
        } catch (Throwable t) {
            logClassFailure("转换器链", name, t);
            throw t;
        }
        if (definition == null) {
            ClassFormatError empty = new ClassFormatError("字节转换器返回 null: " + name);
            logClassFailure("转换器链", name, empty);
            throw empty;
        }

        try {
            Class<?> defined = defineClass(name, definition, 0, definition.length);
            Log.debug("[FIND-PROBE] defineClass 成功: " + name);
            return defined;
        } catch (Throwable t) {
            logClassFailure("defineClass", name, t);
            throw t;
        }
    }

    /**
     * 类定义失败留痕：分开记录「被阻断模组类」与因果链最深层根因，并按根因名形态标注
     * MC/外部缺失类型或模组自有类。不改变异常类型与向上抛投路径。
     *
     * @param stage      失败阶段（转换器链 / defineClass）
     * @param blockedClass 被阻断的模组二进制类名
     * @param t          原始异常
     */
    private void logClassFailure(String stage, String blockedClass, Throwable t) {
        Throwable root = unwrapRoot(t);
        String rootText = root == null ? "" : root.getClass().getName() + ": " + root.getMessage();
        boolean mc = looksIntermediary(rootText);
        Log.warn("[FIND-PROBE] 被阻断模组类: " + blockedClass + "（阶段 " + stage + "）根因="
                + (mc ? "MC/外部缺失类型" : "模组自有类") + " 原始: "
                + t.getClass().getSimpleName() + ": " + t.getMessage()
                + " | 根因: " + rootText);
    }

    /** 根因文本中出现 intermediary MC 名形态（斜杠 / 点分）即归 MC/外部缺失类型。 */
    private static boolean looksIntermediary(String text) {
        if (text == null) {
            return false;
        }
        String flat = text.replace('.', '/');
        return flat.contains("net/minecraft/class_");
    }

    /** 沿因果链展开到最深层异常；无因果链时返回原始异常。 */
    private static Throwable unwrapRoot(Throwable t) {
        Throwable current = t;
        while (current != null && current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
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
