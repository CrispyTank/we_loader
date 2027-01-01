package io.weloader.integrate.weave;

import io.weloader.classloader.ClassByteTransformer;
import io.weloader.classloader.ModClassLoader;
import io.weloader.inject.InjectContext;
import io.weloader.inject.InjectorRegistry;
import io.weloader.inject.WeaveInjector;
import io.weloader.mod.LoadStage;
import io.weloader.mod.ModMetadata;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;
import weave.accessor.AccessorDescriptor;
import weave.core.WeaveFramework;
import weave.intercept.HookKind;
import weave.intercept.InterceptorCallback;
import weave.invoker.InvokerDescriptor;
import weave.loading.ClassBytesSource;
import weave.loading.TransformingClassLoader;
import weave.registration.MixinPhase;
import weave.registration.TargetMatcher;
import weave.validity.AsmValidityGate;
import weave.validity.ValidityGate;
import weave.validity.ValidityResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * weave 注入层适配器：把 weave w1.0 框架桥接到 WE Loader 的 {@link WeaveInjector} SPI。
 *
 * <p>适配器内部持有一个 {@link WeaveFramework} 实例，对外暴露与门面对齐的三类绑定注册入口
 * （accessor / invoker / interceptor），委托内部框架完成登记。</p>
 *
 * <h3>挂载时机与链路</h3>
 * <ol>
 *   <li>CONSTRUCT 阶段：模组 {@link ModClassLoader} 创建之后、入口类加载之前，
 *       {@link #onModConstruct(InjectContext)} 基于加载器 URL 资源构造 {@link ClassBytesSource}，
 *       把框架管线 {@code pipeline()} 与有效性门禁 {@code validityGate()} 包装成
 *       {@link ClassByteTransformer} 挂到该加载器；</li>
 *   <li>类加载：ModClassLoader 从自有 URL 读原始字节 → 管线按 matcher/phase/order 转换 →
 *       门禁校验转换后字节 → defineClass；</li>
 *   <li>五阶段：{@link #onStage(LoadStage)} 记录阶段顺序观测，映射为 weave 侧准备/广播时机；</li>
 *   <li>关闭：{@link #close()} 释放已挂载加载器与缓存引用。</li>
 * </ol>
 *
 * <p>并发语义沿用框架：copy-on-write 绑定、不可变快照；适配器自身不增加可变共享状态。
 * 适配器钩子抛出的异常由 {@link InjectorRegistry} 按既有注入器隔离规则记录后继续，不拖垮加载主线。</p>
 */
public final class WeaveAdapter implements WeaveInjector {

    private final WeaveFramework framework = new WeaveFramework();
    private final Map<String, ModClassLoader> mountedLoaders = new ConcurrentHashMap<>();
    private final Map<String, ClassBytesSource> mountedSources = new ConcurrentHashMap<>();
    private final List<String> mountedModIds = Collections.synchronizedList(new ArrayList<>());
    private final List<LoadStage> recordedStages = Collections.synchronizedList(new ArrayList<>());
    private final List<ValidityResult> gateResults = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger applyCount = new AtomicInteger();
    private volatile boolean closed;

    /**
     * 构造适配器。
     */
    public WeaveAdapter() {
    }

    /**
     * 便捷装配路径：构造适配器并注册到给定注册表。
     *
     * @param registry 注入器注册表
     * @return 已注册的适配器实例
     */
    public static WeaveAdapter attachTo(InjectorRegistry registry) {
        WeaveAdapter adapter = new WeaveAdapter();
        registry.register(adapter);
        return adapter;
    }

    @Override
    public String getId() {
        return "weave-adapter";
    }

    // ------------------------------------------------------------------
    // 三类绑定注册入口（委托内部框架，签名与 WeaveFramework 门面对齐）
    // ------------------------------------------------------------------

    /**
     * 注册 accessor 绑定。
     *
     * @param id               稳定注册身份
     * @param matcher          目标类型匹配器
     * @param phase            粗阶段
     * @param order            阶段内细顺序
     * @param descriptor       字段/位置/角色描述符
     * @param generatedMethodName 生成的访问器方法名
     */
    public void registerAccessor(String id, TargetMatcher matcher, MixinPhase phase, int order,
                                 AccessorDescriptor descriptor, String generatedMethodName) {
        framework.registerAccessor(id, matcher, phase, order, descriptor, generatedMethodName);
    }

    /**
     * 注册 invoker 绑定。
     *
     * @param id               稳定注册身份
     * @param matcher          目标类型匹配器
     * @param phase            粗阶段
     * @param order            阶段内细顺序
     * @param descriptor       方法/位置/描述符/异常标记
     * @param generatedMethodName 生成的调用方法名
     */
    public void registerInvoker(String id, TargetMatcher matcher, MixinPhase phase, int order,
                                InvokerDescriptor descriptor, String generatedMethodName) {
        framework.registerInvoker(id, matcher, phase, order, descriptor, generatedMethodName);
    }

    /**
     * 注册 interceptor 绑定并把回调接入宿主侧分发器。
     *
     * @param id             稳定注册身份
     * @param matcher        目标类型匹配器
     * @param phase          粗阶段
     * @param order          阶段内细顺序
     * @param methodName     目标方法名
     * @param methodDescriptor 目标方法 JVM 描述符
     * @param hookKind       钩子位置（HEAD / RETURN_MODIFY / CANCEL；WRAP 拒绝）
     * @param callback       宿主侧处理器
     */
    public void registerInterceptor(String id, TargetMatcher matcher, MixinPhase phase, int order,
                                    String methodName, String methodDescriptor, HookKind hookKind,
                                    InterceptorCallback callback) {
        framework.registerInterceptor(id, matcher, phase, order, methodName, methodDescriptor,
                hookKind, callback);
    }

    /**
     * @return 三类绑定总数
     */
    public int registrationCount() {
        return framework.registrationCount();
    }

    /**
     * 按当前已挂载模组的类加载器创建框架侧转换加载器（供后续接入与排障）。
     *
     * @param modId         模组 id
     * @param parent       父加载器
     * @param ownedPrefixes 自有二进制名前缀
     * @return 框架侧转换加载器
     */
    public TransformingClassLoader createLoader(String modId, ClassLoader parent, String... ownedPrefixes) {
        ClassBytesSource source = mountedSources.get(modId);
        return framework.createLoader(parent, source, ownedPrefixes);
    }

    // ------------------------------------------------------------------
    // SPI 钩子
    // ------------------------------------------------------------------

    @Override
    public void onModConstruct(InjectContext context) {
        if (closed) {
            return;
        }
        ModClassLoader loader = context.getClassLoader();
        ModMetadata metadata = context.getMetadata();
        String modId = metadata.getId();

        ClassBytesSource source = urlSource(loader);
        mountedSources.put(modId, source);

        ClassByteTransformer transformer = (internalName, original, l) -> {
            byte[] transformed = framework.pipeline().apply(internalName, original, l);
            applyCount.incrementAndGet();
            // 门禁共享单例：每次校验前把 throwaway loader 的 parent 绑到本次被校验类所属的加载器，
            // 避免后挂载模组覆盖前一个加载器导致自有接口/嵌套类在隔离 loader 内不可见。
            ValidityGate gate = framework.validityGate();
            if (gate instanceof AsmValidityGate asmGate) {
                asmGate.setParentClassLoader(l);
            }
            ValidityResult result = gate.validate(transformed);
            gateResults.add(result);
            if (!result.passed()) {
                logGateFailure(modId, internalName, result);
                throw new ClassFormatError("weave 有效性门禁未通过: " + result.reasons());
            }
            return transformed;
        };

        // 追加到转换器链尾：链首已是 ModLoader 挂载的 AW 加宽器，顺序为 AW → weave 管线 → 有效性门禁。
        loader.addTransformer(transformer);
        mountedLoaders.put(modId, loader);
        mountedModIds.add(modId);
        Log.info("weave 适配器已挂载模组加载器: " + modId);
    }

    @Override
    public void onStage(LoadStage stage) {
        if (closed) {
            return;
        }
        recordedStages.add(stage);
    }

    @Override
    public void close() {
        closed = true;
        mountedLoaders.clear();
        mountedSources.clear();
        mountedModIds.clear();
        gateResults.clear();
        Log.info("weave 适配器已释放挂载引用");
    }

    // ------------------------------------------------------------------
    // 观测探针（测试断言与排障用）
    // ------------------------------------------------------------------

    /**
     * @return 已挂载转换器的模组 id 不可变列表
     */
    public List<String> getMountedModIds() {
        synchronized (mountedModIds) {
            return new ArrayList<>(mountedModIds);
        }
    }

    /**
     * @return 是否已挂载指定模组
     */
    public boolean isMounted(String modId) {
        return mountedLoaders.containsKey(modId);
    }

    /**
     * @return 记录到的生命周期阶段顺序
     */
    public List<LoadStage> getRecordedStages() {
        synchronized (recordedStages) {
            return new ArrayList<>(recordedStages);
        }
    }

    /**
     * @return 管线实际执行次数（每目标每次 findClass 计一次）
     */
    public int getPipelineApplyCount() {
        return applyCount.get();
    }

    /**
     * @return 门禁校验结果不可变列表
     */
    public List<ValidityResult> getGateResults() {
        synchronized (gateResults) {
            return new ArrayList<>(gateResults);
        }
    }

    /**
     * 门禁失败留痕：分开标注「被阻断模组类」与根因分类（MC/外部缺失类型 vs 模组自有类）。
     * 只做探针留痕，不放宽结构合法性检查；分类依据根因消息中是否出现 intermediary MC 名形态。
     */
    private static void logGateFailure(String modId, String blockedClass, ValidityResult result) {
        String joined = String.join(" | ", result.reasons());
        boolean mc = looksIntermediary(joined);
        Log.warn("[GATE-PROBE] 被阻断模组类: " + blockedClass + "（mod=" + modId + "）根因分类="
                + (mc ? "MC/外部缺失类型" : "模组自有类") + " 原因: " + joined);
    }

    private static boolean looksIntermediary(String text) {
        if (text == null) {
            return false;
        }
        String flat = text.replace('.', '/');
        MappingRegistry registry = MappingRegistry.getInstance();
        // 抽取消息中出现的类名片段逐一判定；整体含 net/minecraft 形态即归 MC/外部。
        return flat.contains("net/minecraft/class_") || registry.isIntermediaryName(flat);
    }

    private static ClassBytesSource urlSource(ModClassLoader loader) {
        return loader::readOwnResource;
    }
}
