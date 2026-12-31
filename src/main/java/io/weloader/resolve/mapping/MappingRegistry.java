package io.weloader.resolve.mapping;

import io.weloader.util.Log;

/**
 * intermediary ↔ obf ↔ named 三向映射的进程内单例注册表：持有唯一 {@link IntermediaryResolver}，
 * 向类加载器 / 入口解析 / 反射触点提供统一翻译入口。
 *
 * <p>装载策略（见 {@link MappingsLoader}）：本地 mc-sdk 优先 → 离线不联网 → 非离线按需从
 * 受控 Fabric maven 坐标取 tiny 段；任何来源缺失 / 解析失败都登记空模型，所有查询返回 {@code null}
 * 并留痕 {@link Log#warn}，绝不抛裸异常到 MC 主线程。</p>
 *
 * <p>三向联接以 obf 内部名为唯一键：tiny 段提供 intermediary↔obf，client-mappings 段提供
 * obf↔named；intermediary→named 经 intermediary→obf→named 中转。类加载委派仍以
 * intermediary→obf 为准，named 段仅用于展示 / 命名，不参与类委派。</p>
 *
 * <p>线程安全：装载与查询均走同步块 / volatile 可见性；查询方法未命中一律返回 {@code null}。</p>
 */
public final class MappingRegistry {

    private static final MappingRegistry INSTANCE = new MappingRegistry();

    private final Object lock = new Object();
    private volatile IntermediaryResolver resolver;
    private volatile boolean available;
    private volatile boolean loaded;

    private MappingRegistry() {
        this.resolver = new IntermediaryResolver(TinyMappings.empty(), NamedMappings.empty());
        this.available = false;
    }

    /** @return 进程内唯一注册表实例 */
    public static MappingRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * 惰性装载：首次调用时按本地优先 → 安全降级空模型的顺序完成初始化；重复调用幂等。
     * 装载失败只留痕，不抛异常。
     */
    public void ensureLoaded() {
        synchronized (lock) {
            if (loaded) {
                return;
            }
            loaded = true;
            TinyMappings tiny = MappingsLoader.loadTiny();
            NamedMappings named = MappingsLoader.loadNamed();
            TinyMappings tinyModel = tiny == null ? TinyMappings.empty() : tiny;
            NamedMappings namedModel = named == null ? NamedMappings.empty() : named;
            boolean avail = tinyModel.classCount() > 0 || namedModel.classCount() > 0;
            this.resolver = new IntermediaryResolver(tinyModel, namedModel);
            this.available = avail;
            if (avail) {
                Log.info("映射已加载: " + tinyModel.classCount() + " 个类条目（tiny），"
                        + namedModel.classCount() + " 个类条目（named），"
                        + tinyModel.fieldCount() + " 字段，" + tinyModel.methodCount() + " 方法");
            } else {
                Log.warn("映射不可用，已降级空模型：类/字段/方法翻译查询返回 null（不阻断 MC 主线程）");
            }
        }
    }

    // ------------------------------------------------------------------
    // 查询门面（委派给持有的 resolver；未命中返回 null）
    // ------------------------------------------------------------------

    /** @return 当前持有解析器（空模型也非 null） */
    public IntermediaryResolver resolver() {
        return resolver;
    }

    /** @return 是否装载到了非空映射模型；false 时所有翻译查询均返回 null */
    public boolean isAvailable() {
        return available;
    }

    /**
     * intermediary 内部名 → obf 内部名。
     *
     * @param intermediaryInternalName intermediary 内部名（斜杠分隔）
     * @return obf 内部名；未命中返回 {@code null}
     */
    public String intermediaryToObf(String intermediaryInternalName) {
        return resolver.intermediaryToObf(intermediaryInternalName);
    }

    /**
     * obf 内部名 → intermediary 内部名。
     *
     * @param obfInternalName obf 内部名（斜杠分隔）
     * @return intermediary 内部名；未命中返回 {@code null}
     */
    public String obfToIntermediary(String obfInternalName) {
        return resolver.obfToIntermediary(obfInternalName);
    }

    /**
     * obf 内部名 → named FQN（点分）。
     *
     * @param obfInternalName obf 内部名
     * @return named FQN；未命中返回 {@code null}
     */
    public String obfToNamed(String obfInternalName) {
        return resolver.obfToNamed(obfInternalName);
    }

    /**
     * named FQN → obf 内部名。
     *
     * @param namedFqn named 类 FQN（点分）
     * @return obf 内部名；未命中返回 {@code null}
     */
    public String namedToObf(String namedFqn) {
        return resolver.namedToObf(namedFqn);
    }

    /**
     * intermediary 内部名 → named FQN：经 intermediary→obf→named 中转（以 obf 为键）。
     *
     * @param intermediaryInternalName intermediary 内部名（斜杠分隔）
     * @return named FQN；任一段未命中返回 {@code null}
     */
    public String intermediaryToNamed(String intermediaryInternalName) {
        return resolver.intermediaryToNamed(intermediaryInternalName);
    }

    /**
     * intermediary 字段名 → obf 字段名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor        字段描述符
     * @param intermediaryName  intermediary 字段名
     * @return obf 字段名；未命中返回 {@code null}
     */
    public String fieldIntermediaryToObf(String ownerIntermediary, String descriptor, String intermediaryName) {
        return resolver.fieldIntermediaryToObf(ownerIntermediary, descriptor, intermediaryName);
    }

    /**
     * intermediary 方法名 → obf 方法名。
     *
     * @param ownerIntermediary 归属类 intermediary 内部名
     * @param descriptor        方法描述符
     * @param intermediaryName  intermediary 方法名
     * @return obf 方法名；未命中返回 {@code null}
     */
    public String methodIntermediaryToObf(String ownerIntermediary, String descriptor, String intermediaryName) {
        return resolver.methodIntermediaryToObf(ownerIntermediary, descriptor, intermediaryName);
    }

    // ------------------------------------------------------------------
    // 名字形态判定与二进制名翻译
    // ------------------------------------------------------------------

    /**
     * 判断给定类名是否为 intermediary 形态（{@code net/minecraft/.../class_<数字>}）。
     * 兼容点分二进制名与斜杠内部名；null / 空白返回 false。
     *
     * <p>注意：模组自有类（{@code com/example/...} 等）不命中本判定，不会被误当作 MC 类翻译。</p>
     *
     * @param name 类名（二进制点分或内部斜杠形式）
     * @return 是否 intermediary MC 类名
     */
    public boolean isIntermediaryName(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String internal = name.replace('.', '/');
        return MappingNames.isIntermediary(internal);
    }

    /**
     * intermediary 内部名 → obf 内部名；非 intermediary、未命中保留原名（字节码访客 / 反射边界共用）。
     *
     * @param internal 内部名（斜杠形式）
     * @return obf 内部名或原名
     */
    public String translateInternalName(String internal) {
        return MappingNames.translateInternal(resolver, internal);
    }

    /**
     * 翻译 JVM 字段 / 方法描述符内引用的 intermediary 类名；未命中保留原名（字节码访客共用）。
     *
     * @param descriptor 字段或方法描述符
     * @return 描述符文本或原文
     */
    public String translateDescriptor(String descriptor) {
        return MappingNames.translateDescriptor(resolver, descriptor);
    }

    /**
     * 翻译泛型签名（Signature）内对象引用的 intermediary 类名；未命中保留原名。
     *
     * @param signature 类 / 字段 / 方法泛型签名
     * @return 签名文本或原文
     */
    public String translateSignature(String signature) {
        return MappingNames.translateSignature(resolver, signature);
    }

    /**
     * 解析二进制类名：仅当入参为 intermediary 形态时翻译成 obf 二进制名；
     * 非 intermediary 原样返回；intermediary 翻译未命中时返回原名（交由上层按原 ClassNotFound 处理）。
     *
     * @param binaryName 二进制类名（点分）
     * @return 翻译后的二进制名；或原名
     */
    public String resolveBinaryClassName(String binaryName) {
        if (!isIntermediaryName(binaryName)) {
            return binaryName;
        }
        String internal = binaryName.replace('.', '/');
        String obfInternal = resolver.intermediaryToObf(internal);
        if (obfInternal == null) {
            return binaryName;
        }
        return obfInternal.replace('/', '.');
    }

    // ------------------------------------------------------------------
    // 测试 / 装配接缝
    // ------------------------------------------------------------------

    /**
     * 替换持有的解析器（测试夹具注入 / 装配位）。可用性探针由 {@link #setMappings(TinyMappings)}
     * 按模型条目数登记；本方法不改动 {@link #available()} 标记。
     *
     * @param replacement 新解析器；null 按空模型处理
     * @return 替换前的旧解析器（调用方据此还原）
     */
    public IntermediaryResolver replaceResolver(IntermediaryResolver replacement) {
        synchronized (lock) {
            IntermediaryResolver previous = this.resolver;
            this.resolver = replacement == null
                    ? new IntermediaryResolver(TinyMappings.empty(), NamedMappings.empty())
                    : replacement;
            return previous;
        }
    }

    /**
     * 用解析后的映射模型重建解析器（测试夹具注入 / 装配位），仅 tiny 段，named 段置空模型。
     *
     * @param mappings 映射模型；null 按空模型处理
     */
    public void setMappings(TinyMappings mappings) {
        setMappings(mappings, NamedMappings.empty());
    }

    /**
     * 用解析后的映射模型重建解析器（测试夹具注入 / 装配位），并按条目数登记可用性。
     *
     * @param mappings tiny 模型；null 按空模型处理
     * @param named    named 模型；null 按空模型处理
     */
    public void setMappings(TinyMappings mappings, NamedMappings named) {
        synchronized (lock) {
            TinyMappings model = mappings == null ? TinyMappings.empty() : mappings;
            NamedMappings namedModel = named == null ? NamedMappings.empty() : named;
            this.resolver = new IntermediaryResolver(model, namedModel);
            this.available = model.classCount() > 0 || namedModel.classCount() > 0;
        }
    }
}
