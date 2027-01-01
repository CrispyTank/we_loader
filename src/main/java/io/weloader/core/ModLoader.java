package io.weloader.core;

import io.weloader.api.annotation.Entrypoint;
import io.weloader.api.config.ModConfig;
import io.weloader.api.context.ModContext;
import io.weloader.api.context.ModLogger;
import io.weloader.api.event.EventBus;
import io.weloader.api.event.LifecycleEvent;
import io.weloader.api.event.ModConstructEvent;
import io.weloader.api.event.ModInitEvent;
import io.weloader.api.event.ModReadyEvent;
import io.weloader.api.event.ResourceReloadEvent;
import io.weloader.api.registry.ContentRegistry;
import io.weloader.api.registry.Registry;
import io.weloader.classloader.ModClassLoader;
import io.weloader.classloader.SharedModClasspath;
import io.weloader.compat.fabric.FabricMetadataParser;
import io.weloader.compat.neoforge.NeoForgeMetadataParser;
import io.weloader.compat.we.WeNativeMetadataParser;
import io.weloader.core.aw.AccessWidenerModel;
import io.weloader.core.aw.AccessWidenerParser;
import io.weloader.core.aw.AccessWidenerRegistry;
import io.weloader.core.aw.AccessWidenerTransformer;
import io.weloader.core.mapping.MappingRewriteTransformer;
import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.KotlinEntrypointResolver;
import io.weloader.core.compat.ReflectionMapping;
import io.weloader.core.compat.spi.TcclSupport;
import io.weloader.core.compat.modmenu.ModMenuApiRegistry;
import io.weloader.core.compat.fabric.FabricEntrypointDispatcher;
import io.weloader.core.compat.neoforge.NeoBusRegistry;
import io.weloader.core.compat.neoforge.NeoModContainer;
import io.weloader.core.resource.DirResourceAccessor;
import net.fabricmc.fabric.api.client.lifecycle.v1.ClientLifecycleEvents;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import io.weloader.core.resource.JarResourceAccessor;
import io.weloader.core.resource.ResourceAccessor;
import io.weloader.core.LoadReport.FailureKind;
import io.weloader.exception.DependencyException;
import io.weloader.exception.ModEntrypointException;
import io.weloader.exception.ModLoadException;
import io.weloader.exception.ModParseException;
import io.weloader.exception.WeLoaderException;
import io.weloader.inject.InjectorRegistry;
import io.weloader.mod.EntrypointRef;
import io.weloader.mod.LoadStage;
import io.weloader.mod.ModContainer;
import io.weloader.mod.ModMetadata;
import io.weloader.mod.ModSide;
import io.weloader.mod.ModState;
import io.weloader.mod.ModSource;
import io.weloader.resolve.DependencyGraph;
import io.weloader.resolve.FacadeClassRegistry;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.util.Log;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarFile;

/**
 * WE Loader 引擎：发现 → 解析 → 依赖排序 → 类加载/实例化 → 五阶段生命周期调度 → 关闭钩子。
 *
 * <p>本类属于加载器核心，不对模组暴露；模组只可见 {@code io.weloader.api.*}。</p>
 */
public final class ModLoader {

    private static final String ANNOTATION_DESCRIPTOR = "io/weloader/api/annotation/Mod";

    /**
     * 约定方法名扫描顺序：Fabric 主 / 通用约定 + 客户端 / 服务端 / preLaunch 约定。
     * 侧别约束见 {@link #CONVENTION_METHOD_SIDE}；接口 instanceof 派发仍以
     * {@code FabricEntrypointDispatcher} 为准，方法名约定绑定仅作补充。
     */
    private static final List<String> CONVENTION_METHODS =
            Arrays.asList("onInitialize", "init", "onInit", "main",
                    "onInitializeClient", "onInitializeServer", "preLaunch");

    /** 约定方法名 → 侧别约束：client 约定不在 SERVER 侧派发，server 约定不在 CLIENT 侧派发；缺省任意侧。 */
    private static final Map<String, ModSide> CONVENTION_METHOD_SIDE;

    static {
        Map<String, ModSide> side = new HashMap<>();
        side.put("onInitializeClient", ModSide.CLIENT);
        side.put("onInitializeServer", ModSide.SERVER);
        CONVENTION_METHOD_SIDE = Collections.unmodifiableMap(side);
    }

    private static final class EntrypointBinding {
        private final Method method;
        private final LoadStage stage;
        private final Object instance;

        private EntrypointBinding(Method method, LoadStage stage, Object instance) {
            this.method = method;
            this.stage = stage;
            this.instance = instance;
        }
    }

    private static final class Runtime {
        private final ModContainer container;
        private final List<EntrypointBinding> entrypoints = new ArrayList<>();

        private Runtime(ModContainer container) {
            this.container = container;
        }
    }

    private final Path modsDir;
    private final String gameVersion;
    private final EventBus bus = new EventBus();
    private final InjectorRegistry injectorRegistry = new InjectorRegistry();
    private final List<ModContainer> containers = new ArrayList<>();
    private final List<Runtime> runtimes = new ArrayList<>();
    private final List<LoadStage> stageOrder = new ArrayList<>();
    private final List<JarFile> openJars = new ArrayList<>();
    /** 嵌套 jar 临时暂存目录清单（关闭路径统一清理）。 */
    private final List<Path> nestedStagingDirs = new ArrayList<>();
    private final LoadReport report;
    /** 跨模组 Access Widener 聚合注册表。 */
    private final AccessWidenerRegistry awRegistry = new AccessWidenerRegistry();
    /** 共享 AW 加宽转换器：挂载在每条模组加载器链的最前，先于 weave 管线。 */
    private final AccessWidenerTransformer awTransformer = new AccessWidenerTransformer(awRegistry);
    /** 共享映射重写转换器：AW 之后、weave 管线之前，把模组字节码常量池 intermediary 引用改写为 obf。 */
    private final MappingRewriteTransformer mappingRewriteTransformer = new MappingRewriteTransformer();
    /** Fabric 模组聚合共享类路径：仅 Fabric 主 jar / 嵌套 jar 注册，跨模组类兜底委派。 */
    private final SharedModClasspath sharedModClasspath;

    /**
     * 构造加载器（默认非严格模式：坏模组跳过并继续加载其余模组）。
     *
     * @param modsDir     模组目录
     * @param gameVersion 目标游戏版本（如 1.20.1）
     */
    public ModLoader(Path modsDir, String gameVersion) {
        this(modsDir, gameVersion, false);
    }

    /**
     * 构造加载器。
     *
     * @param modsDir     模组目录
     * @param gameVersion 目标游戏版本（如 1.20.1）
     * @param strictMode  严格模式：首个失败即中断加载流程
     */
    public ModLoader(Path modsDir, String gameVersion, boolean strictMode) {
        this.modsDir = modsDir;
        this.gameVersion = gameVersion == null || gameVersion.isBlank() ? "1.20.1" : gameVersion;
        this.report = new LoadReport(strictMode);
        // 预热 intermediary ↔ obf 映射注册表；本地缺失 / 离线不可达时安全降级空模型，不阻断加载。
        MappingRegistry.getInstance().ensureLoaded();
        // Fabric 聚合共享类路径：复用既有 AW 加宽器 + 映射重写转换器，不另造第二套；
        // 仅 Fabric 模组 URL 注册，NEOFORGE / WE 保持隔离。
        this.sharedModClasspath = new SharedModClasspath(ModLoader.class.getClassLoader(),
                List.of(awTransformer, mappingRewriteTransformer));
    }

    /**
     * @return 模组目录
     */
    public Path getModsDir() {
        return modsDir;
    }

    /**
     * @return 全局事件总线
     */
    public EventBus getBus() {
        return bus;
    }

    /**
     * @return 注入器注册表（weave 注入层 SPI 挂载位）
     */
    public InjectorRegistry getInjectorRegistry() {
        return injectorRegistry;
    }

    /**
     * @return 跨模组 Access Widener 聚合注册表
     */
    public AccessWidenerRegistry getAwRegistry() {
        return awRegistry;
    }

    /**
     * @return 共享 AW 加宽转换器
     */
    public AccessWidenerTransformer getAwTransformer() {
        return awTransformer;
    }

    /**
     * @return 已发现的模组容器（按当前排序）
     */
    public List<ModContainer> getContainers() {
        return containers;
    }

    /**
     * @return 结构化加载报告（已加载 / 跳过记录 / 错误计数）
     */
    public LoadReport getReport() {
        return report;
    }

    /**
     * @return 生命周期阶段触发序列（探针用）
     */
    public List<LoadStage> getStageOrder() {
        return new ArrayList<>(stageOrder);
    }

    /**
     * 完整跑一遍：发现 → 解析 → 加载 → 生命周期。
     */
    public void run() {
        discover();
        resolve();
        load();
        lifecycle();
    }

    /**
     * 扫描模组目录，识别三种格式并构建容器。
     */
    public void discover() {
        Log.setStage("DISCOVER");
        Log.info("开始扫描模组目录: " + modsDir + "（游戏版本 " + gameVersion + "）");
        if (!Files.isDirectory(modsDir)) {
            Log.warn("模组目录不存在: " + modsDir + "，按空目录处理");
            return;
        }
        List<Path> candidates;
        try {
            candidates = listCandidates();
        } catch (IOException e) {
            Log.error("模组目录列举失败: " + e.getMessage());
            return;
        }
        for (Path candidate : candidates) {
            try {
                discoverCandidate(candidate);
            } catch (Throwable t) {
                Throwable root = unwrap(t);
                String reason = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
                report.addSkip(candidate.getFileName().toString(), null, "DISCOVER", reason, root,
                        classify(root), null, null);
                Log.error("模组解析失败，已跳过: " + candidate.getFileName() + "，原因: " + reason);
                rethrowIfStrict(t);
            }
        }
        Log.info("发现完成，共 " + containers.size() + " 个模组，跳过 " + report.getSkippedCount() + " 个");
    }

    private List<Path> listCandidates() throws IOException {
        List<Path> result = new ArrayList<>();
        try (var stream = Files.list(modsDir)) {
            stream.filter(p -> Files.isDirectory(p) || p.getFileName().toString().endsWith(".jar"))
                    .forEach(result::add);
        }
        result.sort((a, b) -> a.getFileName().toString().compareTo(b.getFileName().toString()));
        return result;
    }

    private void discoverCandidate(Path candidate) throws IOException {
        ResourceAccessor accessor;
        URL[] urls;
        if (Files.isDirectory(candidate)) {
            accessor = new DirResourceAccessor(candidate);
            urls = new URL[]{candidate.toUri().toURL()};
        } else {
            JarFile jarFile = new JarFile(candidate.toFile());
            openJars.add(jarFile);
            accessor = new JarResourceAccessor(jarFile);
            urls = new URL[]{candidate.toUri().toURL()};
        }

        ModMetadata metadata = detectAndParse(accessor, candidate);
        if (metadata == null) {
            Log.warn("未识别为 WE / Fabric / NeoForge 模组，已跳过: " + candidate.getFileName());
            return;
        }
        loadAccessWidener(accessor, metadata);

        ModClassLoader loader = new ModClassLoader(metadata.getId(), urls,
                ModLoader.class.getClassLoader(), MappingRegistry.getInstance().resolver());
        // 每条 per-mod 加载器绑定 Fabric 聚合共享类路径兜底委派（NEOFORGE/WE 共享集合不收录其 URL，
        // 但引用同一组件为空兜底不影响隔离行为）。
        loader.setSharedClasspath(sharedModClasspath);
        // AW 加宽器先挂到链首；映射重写转换器在 AW 之后、weave 注入管线之前；weave 管线在 onModConstruct 阶段追加到其后（顺序见 ClassByteTransformerChain）。
        loader.addTransformer(awTransformer);
        awTransformer.markMounted(true);
        loader.addTransformer(mappingRewriteTransformer);
        mountNestedJars(accessor, metadata, loader);

        // 仅 Fabric 模组主 jar 进入聚合共享类路径；NEOFORGE / WE 保持按模组隔离。
        if (metadata.getSource() == ModSource.FABRIC) {
            for (URL url : urls) {
                sharedModClasspath.addUrl(url);
            }
        }
        ModContainer container = new ModContainer(metadata, loader, candidate);
        containers.add(container);
        runtimes.add(new Runtime(container));
        CompatRegistry.register(container);
        Log.info("识别模组: " + metadata.getId() + "（" + metadata.getSource() + "，"
                + metadata.getVersion() + "）");
    }

    /**
     * 读取模组元数据指向的 Access Widener 资源并聚合到共享注册表。资源缺失或解析失败只留痕跳过，
     * 不阻断该模组其余加载流程。
     */
    private void loadAccessWidener(ResourceAccessor accessor, ModMetadata metadata) {
        String awPath = metadata.getAccessWidener();
        if (awPath.isBlank()) {
            return;
        }
        try {
            if (!accessor.exists(awPath)) {
                Log.warn("AW 资源不存在，已跳过: " + metadata.getId() + " -> " + awPath);
                return;
            }
            byte[] raw = accessor.read(awPath);
            String text = new String(raw, StandardCharsets.UTF_8);
            AccessWidenerModel model = AccessWidenerParser.parse(text);
            awRegistry.addSource(metadata.getId(), model);
            Log.info("AW 资源已聚合: " + metadata.getId() + " <- " + awPath
                    + "（" + model.getEntries().size() + " 条目，命名空间 " + model.getNamespace() + "）");
        } catch (Throwable t) {
            Log.warn("AW 资源解析失败，已跳过该模组 AW 条目: " + metadata.getId()
                    + " " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
        }
    }

    /**
     * 读取元数据声明的嵌套 jar，落到临时暂存目录后加入模组类加载器搜索路径。
     *
     * <p>单个嵌套 jar 缺失/损坏/解压失败：try/catch Throwable，{@link Log#warn} 留痕并继续
     * 其余条目，不阻断该模组其余流程，也不阻断其他模组。目录形态（{@link DirResourceAccessor}）
     * 暂不提供嵌套 jar 能力，跳过并留痕。</p>
     */
    private void mountNestedJars(ResourceAccessor accessor, ModMetadata metadata, ModClassLoader loader) {
        List<String> nested = metadata.getNestedJars();
        if (nested.isEmpty()) {
            return;
        }
        if (accessor instanceof DirResourceAccessor) {
            Log.warn("目录形态模组暂不挂载嵌套 jar，已跳过: " + metadata.getId() + "（" + nested.size() + " 条）");
            return;
        }
        Path staging;
        try {
            staging = Files.createTempDirectory("weloader-nested-");
            nestedStagingDirs.add(staging);
        } catch (Throwable t) {
            Log.warn("嵌套 jar 暂存目录创建失败，已跳过该模组嵌套 jar: " + metadata.getId()
                    + " " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
            return;
        }
        Path modDir = staging.resolve(safeStagingName(metadata.getId()));
        try {
            Files.createDirectories(modDir);
        } catch (Throwable t) {
            Log.warn("嵌套 jar 暂存子目录创建失败，已跳过: " + metadata.getId()
                    + " " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
            return;
        }
        for (String path : nested) {
            try {
                if (!accessor.exists(path)) {
                    Log.warn("嵌套 jar 不存在，已跳过: " + metadata.getId() + " -> " + path);
                    continue;
                }
                byte[] bytes = accessor.read(path);
                String fileName = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
                Path staged = modDir.resolve(fileName);
                Files.write(staged, bytes);
                URL nestedUrl = staged.toUri().toURL();
                loader.addNestedJar(nestedUrl);
                // Fabric 嵌套 jar 一并进入聚合共享类路径；其余来源不注册。
                if (metadata.getSource() == ModSource.FABRIC) {
                    sharedModClasspath.addUrl(nestedUrl);
                }
                Log.info("嵌套 jar 已入类路径: " + metadata.getId() + " -> " + path);
            } catch (Throwable t) {
                Log.warn("嵌套 jar 挂载失败，已跳过: " + metadata.getId() + " -> " + path
                        + " " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
            }
        }
    }

    private static String safeStagingName(String id) {
        return id == null || id.isBlank() ? "mod" : id.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private ModMetadata detectAndParse(ResourceAccessor accessor, Path candidate) {        if (accessor.exists("fabric.mod.json")) {
            return FabricMetadataParser.parse(accessor);
        }
        if (accessor.exists("META-INF/neoforge.mods.toml") || accessor.exists("META-INF/mods.toml")) {
            return NeoForgeMetadataParser.parse(accessor);
        }
        if (accessor.exists("we.mod.json")) {
            return WeNativeMetadataParser.parse(accessor);
        }
        if (scanAnnotationClass(accessor) != null) {
            ModMetadata metadata = WeNativeMetadataParser.parse(accessor);
            String annotated = scanAnnotationClass(accessor);
            if (!metadata.getEntrypointClasses().isEmpty()) {
                return metadata;
            }
            return new ModMetadata.Builder()
                    .source(metadata.getSource())
                    .side(metadata.getSide())
                    .entrypoint(annotated)
                    .build();
        }
        return null;
    }

    private String scanAnnotationClass(ResourceAccessor accessor) {
        for (String entry : accessor.entries()) {
            if (!entry.endsWith(".class")) {
                continue;
            }
            try {
                byte[] bytes = accessor.read(entry);
                if (containsDescriptor(bytes, ANNOTATION_DESCRIPTOR)) {
                    return classNameFromEntry(entry);
                }
            } catch (IOException ignored) {
                // 单个类读取失败跳过
            }
        }
        return null;
    }

    private boolean containsDescriptor(byte[] bytes, String descriptor) {
        byte[] needle = descriptor.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        outer:
        for (int i = 0; i <= bytes.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (bytes[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private String classNameFromEntry(String entry) {
        return entry.substring(0, entry.length() - 6).replace('/', '.');
    }

    /**
     * 依赖解析与拓扑排序：强制依赖缺失（含被排除依赖的传递依赖）的模组单模组隔离并跳过，
     * 不拖垮其余模组；依赖图仍抛错时清空待加载集合，避免把整批送入加载。
     */
    public void resolve() {
        Log.setStage("DISCOVER");
        Set<String> present = new HashSet<>();
        for (ModContainer c : containers) {
            present.add(c.getMetadata().getId());
        }

        // 迭代排除：依赖缺失或依赖本身被排除的模组一并隔离，直到稳定。
        Set<String> excluded = new HashSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (ModContainer c : containers) {
                String id = c.getMetadata().getId();
                if (excluded.contains(id)) {
                    continue;
                }
                String missing = firstMissingMandatoryDep(c.getMetadata(), present, excluded);
                if (missing != null) {
                    excluded.add(id);
                    changed = true;
                }
            }
        }

        List<ModContainer> survivors = new ArrayList<>();
        for (ModContainer c : containers) {
            String id = c.getMetadata().getId();
            if (excluded.contains(id)) {
                String missing = firstMissingMandatoryDep(c.getMetadata(), present, excluded);
                report.addSkip(String.valueOf(c.getSource().getFileName()), id, "RESOLVE",
                        "依赖缺失: [" + missing + "]，该模组未出现在 mods 目录中", null,
                        FailureKind.MISSING_DEP, null, missing);
                Log.error("模组依赖缺失，已隔离: " + id + "，缺: " + missing);
                continue;
            }
            survivors.add(c);
        }

        List<ModMetadata> ordered;
        try {
            ordered = DependencyGraph.resolve(extractMetadata(survivors));
        } catch (DependencyException e) {
            report.addSkip("-", null, "RESOLVE", e.getMessage(), e, FailureKind.MISSING_DEP, null,
                    extractDepId(e.getMessage()));
            Log.error("依赖解析失败: " + e.getMessage());
            containers.clear();
            runtimes.clear();
            rethrowIfStrict(e);
            return;
        }
        Map<String, ModContainer> byId = new LinkedHashMap<>();
        for (ModContainer c : survivors) {
            byId.put(c.getMetadata().getId(), c);
        }
        containers.clear();
        runtimes.clear();
        for (ModMetadata metadata : ordered) {
            ModContainer container = byId.get(metadata.getId());
            containers.add(container);
            runtimes.add(new Runtime(container));
        }
        Log.info("依赖解析完成，加载顺序: " + orderedIds());
    }

    /** 返回首个缺失的强制依赖 id；缺失 = 不在环境中、未被内置提供、或其依赖本身被排除。 */
    private static String firstMissingMandatoryDep(ModMetadata metadata, Set<String> present,
                                                   Set<String> excluded) {
        for (String dep : metadata.getDepends().keySet()) {
            if (DependencyGraph.isProvided(dep)) {
                continue;
            }
            if (!present.contains(dep) || excluded.contains(dep)) {
                return dep;
            }
        }
        return null;
    }

    private List<ModMetadata> extractMetadata(List<ModContainer> list) {
        List<ModMetadata> result = new ArrayList<>();
        for (ModContainer c : list) {
            result.add(c.getMetadata());
        }
        return result;
    }

    private List<String> orderedIds() {
        List<String> ids = new ArrayList<>();
        for (ModContainer c : containers) {
            ids.add(c.getMetadata().getId());
        }
        return ids;
    }

    /**
     * 加载入口类、实例化、绑定事件订阅与入口方法。
     */
    public void load() {
        Log.setStage("LOAD");
        for (Runtime runtime : runtimes) {
            ModContainer container = runtime.container;
            ModMetadata metadata = container.getMetadata();
            try {
                List<EntrypointRef> entrypointRefs = resolveEntrypointRefs(metadata);
                if (entrypointRefs.isEmpty()) {
                    throw new ModLoadException("模组 [" + metadata.getId() + "] 未声明任何入口类");
                }
                for (EntrypointRef ref : entrypointRefs) {
                    loadEntrypoint(container, runtime, ref);
                }
                container.setState(ModState.LOADED);
                report.addLoaded(container);
            } catch (Throwable t) {
                recordFailure(container, "LOAD", t);
            }
        }
        Log.info("类加载与实例化完成，成功 " + report.getLoadedCount()
                + " 个模组，跳过 " + report.getSkippedCount() + " 个");
    }

    private List<EntrypointRef> resolveEntrypointRefs(ModMetadata metadata) {
        List<EntrypointRef> refs = new ArrayList<>(metadata.getEntrypointRefs());
        for (List<EntrypointRef> sideRefs : metadata.getEntrypointRefsBySide().values()) {
            for (EntrypointRef r : sideRefs) {
                if (!refs.contains(r)) {
                    refs.add(r);
                }
            }
        }
        return refs;
    }

    private void loadEntrypoint(ModContainer container, Runtime runtime, EntrypointRef ref) {
        ModMetadata metadata = container.getMetadata();
        // TCCL 覆盖整条实例化路径：KotlinEntrypointResolver.resolve → EntrypointInstantiator.instantiate
        // 构造入口对象，静态 <clinit> 与 ServiceLoader.load 在这一阶段即触发，早于 invokeEntrypoint 的
        // 无参 method.invoke。TCCL 切到该模组加载器（为空退共享聚合加载器），finally 恢复，使 ServiceLoader
        // 经 TCCL 能枚举到模组 jar 内 META-INF/services provider。
        ClassLoader tccl = resolveTccl(container);
        ClassLoader previousTccl = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(tccl);
        try {
            // weave 注入层挂载时机：类加载器就绪后、入口类加载前
            injectorRegistry.dispatchConstruct(container.getClassLoader(), metadata);
            KotlinEntrypointResolver.Resolved resolved;
            try {
                CompatRegistry.setActive(metadata.getId());
                resolved = KotlinEntrypointResolver.resolve(
                        container.getClassLoader(), ref, metadata.getId());
            } catch (ModEntrypointException e) {
                throw new ModEntrypointException("模组 [" + metadata.getId() + "] 入口解析失败: "
                        + ref.getValue(), e);
            } finally {
                CompatRegistry.setActive(null);
            }
            Class<?> mainClass = resolved.type();
            Object instance = resolved.instance();
            container.setMainClass(mainClass);
            container.setInstance(instance);

            ModMetadata supplemented = supplementFromAnnotation(metadata, mainClass);
            replaceMetadata(container, supplemented);

            ModLogger logger = new ModLoggerImpl(supplemented.getId());
            ModContext context = new ModContext(supplemented.getId(), supplemented.getName(),
                    supplemented.getVersion(), logger, bus, new Registry<>(),
                    new ContentRegistry(), new ModConfig(supplemented.getId()));
            container.setContext(context);

            bus.subscribe(instance);
            if (instance instanceof com.terraformersmc.modmenu.api.ModMenuApi menu) {
                ModMenuApiRegistry.getInstance().register(metadata.getId(), menu);
            }
            bindEntrypoints(runtime, mainClass, instance);
            bindConventionInit(runtime, mainClass, instance);
        } finally {
            Thread.currentThread().setContextClassLoader(previousTccl);
        }
    }

    /**
     * 解析入口路径应使用的线程上下文类加载器：优先该模组自有加载器，为空退 Fabric 聚合共享加载器，
     * 再为空保持当前 TCCL。
     */
    private ClassLoader resolveTccl(ModContainer container) {
        return TcclSupport.resolve(container.getClassLoader(),
                sharedModClasspath == null ? null : sharedModClasspath.asClassLoader());
    }

    @SuppressWarnings("unchecked")
    private ModMetadata supplementFromAnnotation(ModMetadata metadata, Class<?> mainClass) {
        io.weloader.api.annotation.Mod mod =
                mainClass.getAnnotation(io.weloader.api.annotation.Mod.class);
        if (mod == null) {
            return metadata;
        }
        ModMetadata.Builder b = new ModMetadata.Builder()
                .source(metadata.getSource())
                .side(metadata.getSide())
                .id(metadata.getId() == null || metadata.getId().isBlank() ? mod.id() : metadata.getId())
                .name(metadata.getName().isBlank() ? mod.name() : metadata.getName())
                .version(metadata.getVersion().isBlank() ? mod.version() : metadata.getVersion())
                .authors(metadata.getAuthors().isBlank() ? mod.authors() : metadata.getAuthors())
                .description(metadata.getDescription())
                .contributors(metadata.getContributors())
                .modLoader(metadata.getModLoader())
                .loaderVersion(metadata.getLoaderVersion());
        for (Map.Entry<String, String> dep : metadata.getDepends().entrySet()) {
            b.depend(dep.getKey(), dep.getValue());
        }
        for (Map.Entry<String, String> dep : metadata.getOptionalDepends().entrySet()) {
            b.optionalDepend(dep.getKey(), dep.getValue());
        }
        for (EntrypointRef ep : metadata.getEntrypointRefs()) {
            b.entrypoint(ep);
        }
        for (Map.Entry<ModSide, List<EntrypointRef>> sideEntry
                : metadata.getEntrypointRefsBySide().entrySet()) {
            for (EntrypointRef ep : sideEntry.getValue()) {
                b.entrypoint(sideEntry.getKey(), ep);
            }
        }
        return b.build();
    }

    private void replaceMetadata(ModContainer container, ModMetadata metadata) {
        // ModContainer 元数据不可变字段通过反射替换为补充后的实例
        try {
            java.lang.reflect.Field field = ModContainer.class.getDeclaredField("metadata");
            field.setAccessible(true);
            field.set(container, metadata);
        } catch (ReflectiveOperationException e) {
            throw new ModLoadException("模组元数据替换失败: " + metadata.getId(), e);
        }
    }

    private void bindEntrypoints(Runtime runtime, Class<?> mainClass, Object instance) {
        for (Method method : ReflectionMapping.safeMethods(mainClass)) {
            if (!method.isAnnotationPresent(Entrypoint.class)) {
                continue;
            }
            validateEntrypointSignature(method);
            method.setAccessible(true);
            LoadStage stage = method.getAnnotation(Entrypoint.class).stage();
            runtime.entrypoints.add(new EntrypointBinding(method, stage, instance));
        }
    }

    private void validateEntrypointSignature(Method method) {
        int count = method.getParameterCount();
        if (count == 0) {
            return;
        }
        if (count == 1 && method.getParameterTypes()[0].equals(ModContext.class)) {
            return;
        }
        throw new ModEntrypointException("入口方法签名非法: " + method.getDeclaringClass().getName()
                + "#" + method.getName() + "，允许 () 或 (ModContext)");
    }

    private void bindConventionInit(Runtime runtime, Class<?> mainClass, Object instance) {
        if (!runtime.entrypoints.isEmpty()) {
            return;
        }
        ModSide modSide = runtime.container.getMetadata().getSide();
        for (String name : CONVENTION_METHODS) {
            ModSide requiredSide = CONVENTION_METHOD_SIDE.get(name);
            if (!sideAllowed(modSide, requiredSide)) {
                continue;
            }
            for (Method method : ReflectionMapping.safeMethods(mainClass)) {
                if (!method.getName().equals(name)) {
                    continue;
                }
                if (method.getParameterCount() <= 1) {
                    method.setAccessible(true);
                    runtime.entrypoints.add(new EntrypointBinding(method, LoadStage.INIT, instance));
                    return;
                }
            }
        }
    }

    /**
     * 约定方法侧别允许判定：client 约定不在 SERVER 侧派发，server 约定不在 CLIENT 侧派发；
     * 模组侧别 MAIN（通用）与约定缺省任意侧均放行。
     */
    private static boolean sideAllowed(ModSide modSide, ModSide requiredSide) {
        if (requiredSide == null) {
            return true;
        }
        ModSide effective = modSide == null ? ModSide.MAIN : modSide;
        if (effective == ModSide.MAIN) {
            return true;
        }
        return effective == requiredSide;
    }

    /**
     * 按固定顺序执行五阶段生命周期。
     */
    public void lifecycle() {
        Log.setStage("INIT");
        for (LoadStage stage : LoadStage.ordered()) {
            stageOrder.add(stage);
            Log.setStage(stageTag(stage));
            Log.info("进入生命周期阶段: " + stage);
            bus.post(new LifecycleEvent(stage));
            postStageLifecycle(stage);
            injectorRegistry.dispatchStage(stage);
            for (Runtime runtime : runtimes) {
                ModContainer container = runtime.container;
                if (container.getState() == ModState.FAILED) {
                    continue;
                }
                try {
                    invokeStageEntrypoints(runtime, stage);
                } catch (Throwable t) {
                    recordFailure(container, "LIFECYCLE", t);
                }
            }
            dispatchCompatStage(stage);
        }
        // 生命周期全部阶段完成：未失败的容器标记 INITIALIZED（成功加载状态位，门面据此命中）。
        for (Runtime runtime : runtimes) {
            ModContainer container = runtime.container;
            if (container.getState() != ModState.FAILED) {
                container.setState(ModState.INITIALIZED);
            }
        }
        Log.setStage("BOOT");
        Log.info("全部生命周期阶段完成，加载器就绪");
    }

    private void invokeStageEntrypoints(Runtime runtime, LoadStage stage) {
        ModContainer container = runtime.container;
        for (EntrypointBinding binding : runtime.entrypoints) {
            if (binding.stage != stage) {
                continue;
            }
            try {
                invokeEntrypoint(binding.method, binding.instance, container);
            } catch (ModEntrypointException e) {
                throw e;
            } catch (Throwable t) {
                throw new ModEntrypointException("模组 [" + container.getMetadata().getId()
                        + "] 入口方法执行失败: " + t.getMessage(), t);
            }
        }
    }

    private void invokeEntrypoint(Method method, Object instance, ModContainer container) throws ReflectiveOperationException {
        CompatRegistry.setActive(container.getMetadata().getId());
        // 兜一层 TCCL：入口方法反射调用期 TCCL 仍为模组/共享加载器，finally 恢复。
        ClassLoader tccl = resolveTccl(container);
        ClassLoader previousTccl = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(tccl);
        try {
            Log.info("入口方法回调: " + container.getMetadata().getId() + "#" + method.getName());
            if (method.getParameterCount() == 0) {
                method.invoke(instance);
            } else {
                method.invoke(instance, container.getContext());
            }
        } finally {
            Thread.currentThread().setContextClassLoader(previousTccl);
            CompatRegistry.setActive(null);
        }
    }

    private void postStageLifecycle(LoadStage stage) {
        ModSide side = resolveSide();
        switch (stage) {
            case CONSTRUCT:
                bus.post(new ModConstructEvent(side));
                break;
            case INIT:
                bus.post(new ModInitEvent(side));
                break;
            case POST_INIT:
                bus.post(new ResourceReloadEvent("lifecycle"));
                break;
            case READY:
                bus.post(new ModReadyEvent(side));
                break;
            default:
                break;
        }
    }

    private ModSide resolveSide() {
        for (Runtime runtime : runtimes) {
            if (runtime.container.getState() != ModState.FAILED) {
                ModSide side = runtime.container.getMetadata().getSide();
                return side == null ? ModSide.MAIN : side;
            }
        }
        return ModSide.MAIN;
    }

    private void dispatchCompatStage(LoadStage stage) {
        if (stage == LoadStage.INIT) {
            for (Runtime runtime : runtimes) {
                ModContainer container = runtime.container;
                if (container.getState() == ModState.FAILED) {
                    continue;
                }
                String id = container.getMetadata().getId();
                FabricEntrypointDispatcher.dispatch(container);
                Log.info("FMLCommonSetupEvent 派发: " + id);
                NeoBusRegistry.busFor(id).post(new FMLCommonSetupEvent(new NeoModContainer(container), null));
            }
        } else if (stage == LoadStage.READY) {
            Log.info("CLIENT_STARTED 生命周期事件派发");
            ClientLifecycleEvents.fireClientStarted();
        }
    }

    private String stageTag(LoadStage stage) {
        switch (stage) {
            case CONSTRUCT:
                return "LOAD";
            case READY:
                return "BOOT";
            default:
                return "INIT";
        }
    }

    /**
     * 记录单模组失败并结构化归类；非严格模式下继续加载其余模组，不把裸异常抛到主线程。
     *
     * @param container 模组容器
     * @param stage     失败阶段
     * @param t         原始异常
     */
    private void recordFailure(ModContainer container, String stage, Throwable t) {
        container.setState(ModState.FAILED);
        Throwable root = unwrap(t);
        FailureKind kind = classify(root);
        String missingClass = kind == FailureKind.MISSING_CLASS ? resolveClassName(root) : null;
        if (kind == FailureKind.MISSING_CLASS && FacadeClassRegistry.isProvidedFacadeClass(missingClass)) {
            kind = FailureKind.FACADE;
        }
        // 链接缺失符号三向留痕：intermediary 原名 + 已尝试 obf 名 + 可拿到 named 名；映射不可查时为 null。
        String attemptedObf = null;
        String namedName = null;
        if (missingClass != null) {
            MappingRegistry mapping = MappingRegistry.getInstance();
            if (mapping.isIntermediaryName(missingClass)) {
                String internal = missingClass.replace('.', '/');
                attemptedObf = mapping.intermediaryToObf(internal);
                namedName = mapping.intermediaryToNamed(internal);
            }
        }
        String reason = describeReason(root, missingClass);
        report.addSkip(String.valueOf(container.getSource().getFileName()),
                container.getMetadata().getId(), stage, reason, root, kind, missingClass, null,
                attemptedObf, namedName);
        Log.error("模组加载失败，已隔离: " + container.getMetadata().getId() + "，阶段 " + stage
                + "，归类 " + kind + "，原因: " + reason, root);
        rethrowIfStrict(t);
    }

    /** 生成可读原因：缺类时把二进制名/资源名归一为点分 FQN。 */
    private static String describeReason(Throwable root, String missingClass) {
        if (missingClass != null) {
            return "入口类不存在: " + missingClass;
        }
        String raw = root.getMessage();
        return raw == null || raw.isBlank() ? root.getClass().getSimpleName() : raw;
    }

    /** 沿因果链取最深层异常。 */
    private static Throwable unwrap(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        return cur;
    }

    /** 沿因果链扫描归类：缺类异常优先，其次解析/依赖/运行期，最后门面缺口。 */
    private static FailureKind classify(Throwable t) {
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            if (cur instanceof ClassNotFoundException || cur instanceof NoClassDefFoundError
                    || cur instanceof NoSuchMethodError || cur instanceof NoSuchFieldError) {
                return FailureKind.MISSING_CLASS;
            }
        }
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            String msg = cur.getMessage();
            if (msg != null && (msg.contains("NoClassDefFoundError")
                    || msg.contains("ClassNotFoundException"))) {
                return FailureKind.MISSING_CLASS;
            }
        }
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            if (cur instanceof ModParseException) {
                return FailureKind.PARSE;
            }
            if (cur instanceof DependencyException) {
                return FailureKind.MISSING_DEP;
            }
        }
        if (containsMessage(t, "未声明任何入口类")) {
            return FailureKind.FACADE;
        }
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            if (cur instanceof ModEntrypointException || cur instanceof ModLoadException) {
                return FailureKind.RUNTIME;
            }
        }
        return FailureKind.OTHER;
    }

    /** 沿因果链找缺失类名；异常消息嵌入 {@code NoClassDefFoundError: X} 时回退解析。 */
    private static String resolveClassName(Throwable t) {
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            if (cur instanceof ClassNotFoundException || cur instanceof NoClassDefFoundError) {
                String msg = cur.getMessage();
                if (msg != null && !msg.isBlank()) {
                    return normalizeClass(msg);
                }
            }
        }
        String msg = t.getMessage();
        if (msg != null) {
            for (String tag : new String[]{"NoClassDefFoundError", "ClassNotFoundException"}) {
                int i = msg.indexOf(tag);
                if (i >= 0) {
                    int colon = msg.indexOf(':', i);
                    if (colon >= 0) {
                        String tok = msg.substring(colon + 1).trim().split("[\\s\\],\\[]")[0];
                        if (!tok.isBlank()) {
                            return normalizeClass(tok);
                        }
                    }
                }
            }
            return normalizeClass(msg);
        }
        return t.getClass().getName();
    }

    private static String normalizeClass(String s) {
        String out = s;
        if (out.endsWith(".class")) {
            out = out.substring(0, out.length() - 6);
        }
        return out.replace('/', '.');
    }

    private static boolean containsMessage(Throwable t, String fragment) {
        for (Throwable cur = t; cur != null; cur = cur.getCause()) {
            if (cur.getMessage() != null && cur.getMessage().contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    /** 从依赖异常消息中提取首个方括号内的依赖 id。 */
    private static String extractDepId(String message) {
        if (message == null) {
            return null;
        }
        int l = message.indexOf('[');
        int r = message.indexOf(']', l + 1);
        if (l >= 0 && r > l) {
            return message.substring(l + 1, r);
        }
        return null;
    }

    /**
     * 严格模式下把异常重新抛出以中断流程；非严格模式仅记录在报告中。
     *
     * @param t 捕获到的异常
     */
    private void rethrowIfStrict(Throwable t) {
        if (!report.isStrictMode()) {
            return;
        }
        if (t instanceof WeLoaderException we) {
            throw we;
        }
        throw new ModLoadException("严格模式下首个失败中断: " + t.getMessage(), t);
    }

    /**
     * 关闭钩子：释放类加载器与 jar 句柄。
     */
    public void shutdown() {
        Log.setStage("BOOT");
        Log.info("执行关闭钩子，释放模组资源");
        injectorRegistry.closeAll();
        CompatRegistry.clear();
        NeoBusRegistry.clear();
        ClientLifecycleEvents.clear();
        for (ModContainer container : containers) {
            container.setState(ModState.CLOSED);
            try {
                container.getClassLoader().close();
            } catch (IOException e) {
                Log.warn("类加载器关闭失败: " + container.getMetadata().getId() + "，原因: " + e.getMessage());
            }
        }
        for (JarFile jarFile : openJars) {
            try {
                jarFile.close();
            } catch (IOException ignored) {
                // 句柄释放失败忽略
            }
        }
        for (Path staging : nestedStagingDirs) {
            deleteStagingDir(staging);
        }
        nestedStagingDirs.clear();
        // 释放 Fabric 聚合共享类路径加载器句柄；失败仅留痕，不抛。
        sharedModClasspath.close();
    }

    /**
     * 递归删除嵌套 jar 暂存目录；清理失败仅 warn 留痕，不抛异常。
     */
    private void deleteStagingDir(Path dir) {
        try {
            if (!Files.exists(dir)) {
                return;
            }
            List<Path> all = new ArrayList<>();
            try (var walk = Files.walk(dir)) {
                walk.forEach(all::add);
            }
            // 自底向上删除：文件先于目录。
            List<Path> reversed = new ArrayList<>(all);
            Collections.reverse(reversed);
            for (Path p : reversed) {
                Files.deleteIfExists(p);
            }
        } catch (Throwable t) {
            Log.warn("嵌套 jar 暂存目录清理失败: " + dir
                    + " " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
        }
    }

}
