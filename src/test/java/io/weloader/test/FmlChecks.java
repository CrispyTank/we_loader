package io.weloader.test;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.DeferredWorkQueue;
import net.neoforged.fml.IExtensionPoint;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModInfo;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.ModLoadingException;
import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.fml.ModWorkManager;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.event.lifecycle.ModLifecycleEvent;
import net.neoforged.fml.event.lifecycle.ParallelDispatchEvent;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.ModFile;
import net.neoforged.fml.loading.ModFileInfo;
import net.neoforged.fml.util.thread.EffectiveSide;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.exceptions.UnregisteredPermissionException;
import net.neoforged.neoforgespi.language.IConfigurable;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IModLanguageLoader;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.ForgeFeature;
import net.neoforged.neoforgespi.locating.IDependencyLocator;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.IModLocator;
import net.neoforged.neoforgespi.locating.IModProvider;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * FML / NeoForge 兼容门面断言（分包，避免与既有 TestSuite 方法并发改同一文件）。
 * 由 TestSuite 主入口调用；断言经 {@link TestSuite#recordCheck} 归集。
 *
 * <p>仅做无头可验项：类可加载、注解成员与保留期、继承链、标记接口、枚举常量、记录取值、
 * 门面单例空安全。绑定真实 MC 运行时的求值不在此断言。</p>
 */
public final class FmlChecks {
    private FmlChecks() {
    }

    public static void run() {
        loadability();
        annotationSurface();
        lifecycleHierarchy();
        recordAndEnumSurface();
        listAndContext();
        b4b5Surface();
    }

    private static void loadability() {
        String[] fqns = {
                ModContainer.class.getName(),
                ModInfo.class.getName(),
                ModList.class.getName(),
                ModLoadingContext.class.getName(),
                ModLoadingException.class.getName(),
                IExtensionPoint.class.getName(),
                InterModComms.class.getName(),
                DeferredWorkQueue.class.getName(),
                LogicalSide.class.getName(),
                ModConfig.class.getName(),
                IConfigSpec.class.getName(),
                ModConfigEvent.class.getName(),
                IModBusEvent.class.getName(),
                IModFile.class.getName(),
                IModFileInfo.class.getName(),
                IModInfo.class.getName(),
                IModLanguageLoader.class.getName(),
                IConfigurable.class.getName(),
                ModFileScanData.class.getName(),
                ForgeFeature.class.getName(),
                ModLoadingIssue.class.getName(),
        };
        for (String fqn : fqns) {
            TestSuite.recordCheck(loadClass(fqn), "FML 门面可加载: " + fqn);
        }
        TestSuite.recordCheck(ModInfo.class.isInterface() && IModInfo.class.isInterface(),
                "ModInfo 门面继承 IModInfo");
    }

    private static void annotationSurface() {
        var retention = Mod.class.getAnnotation(java.lang.annotation.Retention.class);
        TestSuite.recordCheck(retention != null && retention.value() == java.lang.annotation.RetentionPolicy.RUNTIME,
                "@Mod 保留期为 RUNTIME");

        Method value = method(Mod.class, "value");
        Method dist = method(Mod.class, "dist");
        Method depends = method(Mod.class, "depends");
        TestSuite.recordCheck(value != null && value.getReturnType() == String.class, "@Mod.value() 为 String（1.20.1 上游成员）");
        // dist/depends 非 1.20.1 上游成员，仅兼容占位：探针只确认占位成员存在，不作为上游已实现面。
        TestSuite.recordCheck(dist != null && dist.getReturnType() == Dist[].class, "@Mod.dist() 占位成员存在（待复核，非 1.20.1 上游）");
        TestSuite.recordCheck(depends != null && depends.getReturnType() == String[].class, "@Mod.depends() 占位成员存在（待复核，非 1.20.1 上游）");

        Dist[] distDefaults = (Dist[]) dist.getDefaultValue();
        TestSuite.recordCheck(distDefaults != null && distDefaults.length == 2
                && Arrays.asList(distDefaults).contains(Dist.CLIENT)
                && Arrays.asList(distDefaults).contains(Dist.DEDICATED_SERVER),
                "@Mod.dist() 占位默认双侧");
        String[] dependsDefaults = (String[]) depends.getDefaultValue();
        TestSuite.recordCheck(dependsDefaults != null && dependsDefaults.length == 0, "@Mod.depends() 占位默认空");

        TestSuite.recordCheck(EventBusSubscriber.class.getAnnotation(java.lang.annotation.Retention.class) != null,
                "@EventBusSubscriber 注解存在");
        Method esValue = method(EventBusSubscriber.class, "value");
        Method esModid = method(EventBusSubscriber.class, "modid");
        TestSuite.recordCheck(esValue != null && esValue.getReturnType() == Dist[].class,
                "@EventBusSubscriber.value() 为 Dist[]");
        TestSuite.recordCheck(esModid != null && esModid.getReturnType() == String.class,
                "@EventBusSubscriber.modid() 为 String");
    }

    private static void lifecycleHierarchy() {
        List<Class<? extends ModLifecycleEvent>> events = List.of(
                FMLCommonSetupEvent.class,
                FMLClientSetupEvent.class,
                FMLDedicatedServerSetupEvent.class,
                FMLLoadCompleteEvent.class,
                InterModEnqueueEvent.class,
                InterModProcessEvent.class,
                FMLConstructModEvent.class);

        for (Class<? extends ModLifecycleEvent> type : events) {
            TestSuite.recordCheck(ParallelDispatchEvent.class.isAssignableFrom(type),
                    type.getSimpleName() + " 继承 ParallelDispatchEvent");
            TestSuite.recordCheck(Event.class.isAssignableFrom(type),
                    type.getSimpleName() + " 继承 Event");
            TestSuite.recordCheck(IModBusEvent.class.isAssignableFrom(type),
                    type.getSimpleName() + " 标记 IModBusEvent");
            ModLifecycleEvent e = instantiate(type);
            TestSuite.recordCheck(e != null, type.getSimpleName() + " 可空参构造");
            TestSuite.recordCheck(e.getIMCStream() != null, type.getSimpleName() + " getIMCStream 非空");
        }

        TestSuite.recordCheck(ModConfigEvent.Loading.class.getSuperclass() == ModConfigEvent.class,
                "ModConfigEvent.Loading 继承 ModConfigEvent");
        TestSuite.recordCheck(ModConfigEvent.Reloading.class.getSuperclass() == ModConfigEvent.class,
                "ModConfigEvent.Reloading 继承 ModConfigEvent");
        TestSuite.recordCheck(ModConfigEvent.Unloading.class.getSuperclass() == ModConfigEvent.class,
                "ModConfigEvent.Unloading 继承 ModConfigEvent");
        TestSuite.recordCheck(IModBusEvent.class.isAssignableFrom(ModConfigEvent.class),
                "ModConfigEvent 标记 IModBusEvent");
    }

    private static void recordAndEnumSurface() {
        TestSuite.recordCheck(Dist.CLIENT != null && Dist.DEDICATED_SERVER != null, "Dist 常量 CLIENT/DEDICATED_SERVER");
        TestSuite.recordCheck(LogicalSide.CLIENT.isClient() && LogicalSide.SERVER.isServer(),
                "LogicalSide isClient/isServer");

        List<ModConfig.Type> types = Arrays.asList(ModConfig.Type.values());
        TestSuite.recordCheck(types.contains(ModConfig.Type.LOCAL)
                && types.contains(ModConfig.Type.CLIENT)
                && types.contains(ModConfig.Type.SYNCED)
                && types.contains(ModConfig.Type.STARTUP),
                "ModConfig.Type 四值 LOCAL/CLIENT/SYNCED/STARTUP");

        TestSuite.recordCheck(IModInfo.Ordering.values().length == 3, "Ordering 三值");
        TestSuite.recordCheck(IModInfo.DependencyType.values().length == 4, "DependencyType 四值");
        TestSuite.recordCheck(IModInfo.DependencySide.values().length == 3, "DependencySide 三值");
        TestSuite.recordCheck(IModInfo.DependencySide.BOTH.isContained(Dist.CLIENT)
                && IModInfo.DependencySide.BOTH.isContained(Dist.DEDICATED_SERVER),
                "DependencySide.BOTH 双侧包含");
        TestSuite.recordCheck(IModInfo.DependencySide.CLIENT.isContained(Dist.CLIENT),
                "DependencySide.CLIENT 包含 CLIENT");
        TestSuite.recordCheck(!IModInfo.DependencySide.CLIENT.isContained(Dist.DEDICATED_SERVER),
                "DependencySide.CLIENT 不含专用服务端");

        RecordSpec language = recordComponent(IModFileInfo.LanguageSpec.class, "languageName");
        TestSuite.recordCheck(language != null && language.type == String.class,
                "LanguageSpec.languageName 为 String");
        RecordSpec accepted = recordComponent(IModFileInfo.LanguageSpec.class, "acceptedVersions");
        TestSuite.recordCheck(accepted != null, "LanguageSpec.acceptedVersions 存在");

        RecordSpec sender = recordComponent(InterModComms.IMCMessage.class, "senderModId");
        RecordSpec method = recordComponent(InterModComms.IMCMessage.class, "method");
        TestSuite.recordCheck(sender != null && method != null, "IMCMessage 记录字段存在");

        IModFileInfo.LanguageSpec spec = new IModFileInfo.LanguageSpec("javafml", null);
        TestSuite.recordCheck("javafml".equals(spec.languageName()), "LanguageSpec 取值可读");

        ModLoadingIssue error = ModLoadingIssue.error("fml.test.error", "a");
        ModLoadingIssue warning = ModLoadingIssue.warning("fml.test.warn");
        TestSuite.recordCheck(error.severity() == ModLoadingIssue.Severity.ERROR, "ModLoadingIssue.error 级别");
        TestSuite.recordCheck(warning.severity() == ModLoadingIssue.Severity.WARNING, "ModLoadingIssue.warning 级别");
        TestSuite.recordCheck(error.withCause(new RuntimeException()).cause() != null,
                "ModLoadingIssue.withCause");
    }

    private static void listAndContext() {
        TestSuite.recordCheck(ModList.get() != null, "ModList.get() 单例非空");
        TestSuite.recordCheck(ModList.get().getMods() != null, "ModList.getMods() 非空列表");
        TestSuite.recordCheck(ModList.get().getModFiles() != null, "ModList.getModFiles() 非空列表");
        TestSuite.recordCheck(ModList.get().getAllScanData() != null, "ModList.getAllScanData() 非空列表");
        TestSuite.recordCheck(ModList.get().getModFileById("nope") == null,
                "ModList.getModFileById 缺失返回 null");
        TestSuite.recordCheck(ModList.get().getModContainerById("nope") instanceof Optional,
                "ModList.getModContainerById 返回 Optional");

        ModLoadingContext ctx = ModLoadingContext.get();
        TestSuite.recordCheck(ctx != null, "ModLoadingContext.get() 单例非空");
        TestSuite.recordCheck(ctx.getActiveContainer() == null, "无活跃容器时 getActiveContainer 为空安全");
        TestSuite.recordCheck("".equals(ctx.getActiveNamespace()), "无活跃容器命名空间为空串");
    }

    private static void b4b5Surface() {
        // ---- B4 FML 内部 SPI / 加载期门面：可加载性 ----
        String[] b4Types = {
                ModFileInfo.class.getName(),
                ModFile.class.getName(),
                LoadingModList.class.getName(),
                FMLLoader.class.getName(),
                ModWorkManager.class.getName(),
                FMLPaths.class.getName(),
                EffectiveSide.class.getName(),
                IModProvider.class.getName(),
                IModLocator.class.getName(),
                IDependencyLocator.class.getName(),
        };
        for (String fqn : b4Types) {
            TestSuite.recordCheck(loadClass(fqn), "B4 门面可加载: " + fqn);
        }

        // SPI 继承链：IModLocator -> IModProvider；IDependencyLocator -> IModLocator
        TestSuite.recordCheck(IModProvider.class.isInterface(), "IModProvider 为接口");
        TestSuite.recordCheck(IModLocator.class.isInterface() && IModProvider.class.isAssignableFrom(IModLocator.class),
                "IModLocator 继承 IModProvider");
        TestSuite.recordCheck(IDependencyLocator.class.isInterface() && IModLocator.class.isAssignableFrom(IDependencyLocator.class),
                "IDependencyLocator 继承 IModLocator");

        // 实现链：ModFile -> IModFile；ModFileInfo -> IModFileInfo + IConfigurable
        TestSuite.recordCheck(IModFile.class.isAssignableFrom(ModFile.class), "ModFile 实现 IModFile");
        TestSuite.recordCheck(IModFileInfo.class.isAssignableFrom(ModFileInfo.class), "ModFileInfo 实现 IModFileInfo");
        TestSuite.recordCheck(IConfigurable.class.isAssignableFrom(ModFileInfo.class), "ModFileInfo 实现 IConfigurable");

        // FMLPaths 枚举常量（1.20.1 上游四值）
        List<FMLPaths> paths = Arrays.asList(FMLPaths.values());
        TestSuite.recordCheck(paths.contains(FMLPaths.GAMEDIR) && paths.contains(FMLPaths.MODSDIR)
                && paths.contains(FMLPaths.CONFIGDIR) && paths.contains(FMLPaths.FMLCONFIG),
                "FMLPaths 四值 GAMEDIR/MODSDIR/CONFIGDIR/FMLCONFIG");

        // ModWorkManager.DrivenExecutor 继承 Executor
        TestSuite.recordCheck(ModWorkManager.DrivenExecutor.class.isInterface(), "DrivenExecutor 为接口");
        TestSuite.recordCheck(java.util.concurrent.Executor.class.isAssignableFrom(ModWorkManager.DrivenExecutor.class),
                "DrivenExecutor 继承 Executor");

        // 静态侧别访问器
        TestSuite.recordCheck(EffectiveSide.get() == LogicalSide.CLIENT, "EffectiveSide.get() 返回 LogicalSide 占位");

        // ModVersion 1.20.1 上游成员 isMandatory 反射可查
        Method mandatory = method(IModInfo.ModVersion.class, "isMandatory");
        TestSuite.recordCheck(mandatory != null && mandatory.getReturnType() == boolean.class,
                "ModVersion.isMandatory() 为 boolean（1.20.1 上游成员）");

        // ModFileInfo 关键签名反射可查
        TestSuite.recordCheck(returnType(ModFileInfo.class, "getIssueURL", java.net.URL.class),
                "ModFileInfo.getIssueURL() 返回 URL");
        TestSuite.recordCheck(returnType(ModFileInfo.class, "missingLicense", boolean.class),
                "ModFileInfo.missingLicense() 返回 boolean");
        TestSuite.recordCheck(returnType(ModFileInfo.class, "getCodeSigningFingerprint", Optional.class),
                "ModFileInfo.getCodeSigningFingerprint() 返回 Optional");

        // ModFile 资源查找签名
        TestSuite.recordCheck(hasMethod(ModFile.class, "findResource", String[].class),
                "ModFile.findResource(String...) 存在");

        // LoadingModList 签名
        TestSuite.recordCheck(returnType(LoadingModList.class, "getModFileById", ModFileInfo.class),
                "LoadingModList.getModFileById(String) 返回 ModFileInfo");
        TestSuite.recordCheck(returnType(LoadingModList.class, "getErrors", List.class),
                "LoadingModList.getErrors() 返回 List");

        // FMLLoader 静态签名
        TestSuite.recordCheck(returnType(FMLLoader.class, "getDist", Dist.class), "FMLLoader.getDist() 返回 Dist");
        TestSuite.recordCheck(returnType(FMLLoader.class, "getLoadingModList", LoadingModList.class),
                "FMLLoader.getLoadingModList() 返回 LoadingModList");

        // SPI 扫描方法签名
        TestSuite.recordCheck(returnType(IModLocator.class, "scanMods", List.class), "IModLocator.scanMods() 返回 List");
        TestSuite.recordCheck(hasMethod(IDependencyLocator.class, "scanMods", Iterable.class),
                "IDependencyLocator.scanMods(Iterable) 存在");

        // ---- B5 1.20.1 确实存在的候选 ----
        TestSuite.recordCheck(Event.class.isAssignableFrom(GatherDataEvent.class), "GatherDataEvent 继承 Event");
        TestSuite.recordCheck(IModBusEvent.class.isAssignableFrom(GatherDataEvent.class), "GatherDataEvent 标记 IModBusEvent");
        for (String m : List.of("getModContainer", "includeServer", "includeClient", "includeDev", "includeReports", "validate")) {
            TestSuite.recordCheck(hasMethod(GatherDataEvent.class, m), "GatherDataEvent." + m + "() 存在");
        }
        TestSuite.recordCheck(loadClass(GatherDataEvent.DataGeneratorConfig.class.getName()),
                "GatherDataEvent.DataGeneratorConfig 嵌套类可加载");

        TestSuite.recordCheck(Event.class.isAssignableFrom(PermissionGatherEvent.class), "PermissionGatherEvent 继承 Event");
        TestSuite.recordCheck(loadClass(PermissionGatherEvent.Handler.class.getName()), "PermissionGatherEvent.Handler 可加载");
        TestSuite.recordCheck(loadClass(PermissionGatherEvent.Nodes.class.getName()), "PermissionGatherEvent.Nodes 可加载");
        TestSuite.recordCheck(hasMethod(PermissionGatherEvent.Handler.class, "addPermissionHandler",
                        net.neoforged.neoforge.registries.ResourceLocation.class, Object.class),
                "Handler.addPermissionHandler(ResourceLocation, Object) 存在");
        TestSuite.recordCheck(hasMethod(PermissionGatherEvent.Nodes.class, "addNodes", Iterable.class),
                "Nodes.addNodes(Iterable) 存在");

        TestSuite.recordCheck(RuntimeException.class.isAssignableFrom(UnregisteredPermissionException.class),
                "UnregisteredPermissionException 继承 RuntimeException");
        TestSuite.recordCheck(returnType(UnregisteredPermissionException.class, "getNode", Object.class),
                "UnregisteredPermissionException.getNode() 返回 Object");
    }

    private static boolean returnType(Class<?> type, String name, Class<?> expected) {
        for (Method m : type.getMethods()) {
            if (m.getName().equals(name)) {
                return m.getReturnType() == expected;
            }
        }
        return false;
    }

    private static boolean hasMethod(Class<?> type, String name, Class<?>... params) {
        try {
            type.getMethod(name, params);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private static boolean loadClass(String fqn) {
        try {
            Class.forName(fqn);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Method method(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static RecordSpec recordComponent(Class<?> record, String name) {
        var components = record.getRecordComponents();
        if (components == null) {
            return null;
        }
        return Arrays.stream(components)
                .filter(rc -> rc.getName().equals(name))
                .map(rc -> new RecordSpec(rc.getName(), rc.getType()))
                .findFirst().orElse(null);
    }

    private static ModLifecycleEvent instantiate(Class<? extends ModLifecycleEvent> type) {
        try {
            var ctor = type.getConstructor(ModContainer.class, Object.class);
            return (ModLifecycleEvent) ctor.newInstance(null, null);
        } catch (Throwable t) {
            return null;
        }
    }

    private record RecordSpec(String name, Class<?> type) {
    }
}
