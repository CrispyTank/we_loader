package io.weloader.test;

import io.weloader.classloader.ModClassLoader;
import io.weloader.classloader.SharedModClasspath;
import io.weloader.core.compat.mixin.BindingSnapshot;
import io.weloader.core.compat.mixin.InjectSpecInput;
import io.weloader.core.compat.mixin.MixinCompatAdapter;
import io.weloader.core.compat.mixin.MixinConfig;
import io.weloader.core.compat.mixin.MixinConfigParser;
import io.weloader.core.compat.mixin.MixinSpec;
import io.weloader.core.compat.mixin.MixinSpecParser;
import io.weloader.core.compat.spi.ServiceProbe;
import io.weloader.core.compat.spi.TcclSupport;
import io.weloader.core.compat.event.FabricEventRegistry;
import io.weloader.integrate.weave.WeaveAdapter;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * beta.9 离线校验：TCCL 切换/恢复、ServiceLoader 服务文件可见性、Fabric 事件句柄回填与注册取回、
 * Mixin JSON 配置解析与目标翻译。
 *
 * <p>红线：全部夹具为合成临时目录 + 虚构包 {@code com.weloader.synth}；不引用真实 MC 类、真实 mappings
 * blob、真实 mod jar 或 evidence 目录。真实 MC 对象、客户端单例/User UUID、渲染通道、世界实体机制、
 * Create 外部运行时、Kotlin 协程兼容性仍为 BLOCKED-on-real-MC，不在本 harness 冒充已验。</p>
 */
public final class EventSpiMixinChecks {

    /** 合成 SPI 服务接口（测试源码内定义，非真实 MC 类型）。 */
    public interface SynthService {
        String name();
    }

    private EventSpiMixinChecks() {
    }

    public static void run() throws Exception {
        checkTcclResolveAndRestore();
        checkServiceFileVisibleViaShared();
        checkEventHandleBackfillAndRetrieve();
        checkServiceProbeEmptyNoThrow();
        checkServerLifecycleHandles();
        checkMixinConfigParse();
        checkMixinConfigBindingSnapshot();
    }

    // ---------- 1. TCCL 解析优先级 + with 切换/恢复 ----------

    private static void checkTcclResolveAndRestore() {
        ModClassLoader modLoader = new ModClassLoader("probe", new URL[0],
                EventSpiMixinChecks.class.getClassLoader());
        SharedModClasspath shared = new SharedModClasspath(
                EventSpiMixinChecks.class.getClassLoader(), List.of());
        ClassLoader sharedLoader = shared.asClassLoader();

        TestSuite.recordCheck(TcclSupport.resolve(modLoader, sharedLoader) == modLoader,
                "TcclSupport 解析优先取模组自有加载器");
        TestSuite.recordCheck(TcclSupport.resolve(null, sharedLoader) == sharedLoader,
                "TcclSupport 自有加载器为空退共享聚合加载器");
        ClassLoader before = Thread.currentThread().getContextClassLoader();
        TestSuite.recordCheck(TcclSupport.resolve(null, null) == before,
                "TcclSupport 两者皆空保持当前 TCCL");

        ClassLoader captured = TcclSupport.with(sharedLoader,
                () -> Thread.currentThread().getContextClassLoader());
        TestSuite.recordCheck(captured == sharedLoader, "with 动作执行期 TCCL 为目标共享加载器");
        TestSuite.recordCheck(Thread.currentThread().getContextClassLoader() == before,
                "with 返回后 TCCL 无条件恢复为原值");
        shared.close();
    }

    // ---------- 2. 服务文件经共享加载器可见 ----------

    private static void checkServiceFileVisibleViaShared() throws Exception {
        Path tmp = Files.createTempDirectory("event-spi-svc");
        try {
            Path meta = tmp.resolve("META-INF/services");
            Files.createDirectories(meta);
            String serviceFile = "META-INF/services/" + SynthService.class.getName();
            Files.writeString(meta.resolve(SynthService.class.getName()),
                    "com.weloader.synth.spi.SynthProvider\n");

            SharedModClasspath shared = new SharedModClasspath(
                    EventSpiMixinChecks.class.getClassLoader(), List.of());
            shared.addUrl(tmp.toUri().toURL());
            URL resource = shared.asClassLoader().getResource(serviceFile);
            TestSuite.recordCheck(resource != null,
                    "服务文件经共享加载器 getResource 可见: " + serviceFile);
            shared.close();
        } finally {
            deleteRecursively(tmp);
        }
    }

    // ---------- 3. 回填 Event 句柄非 null、register 后可取回、单监听 invoker 透传 ----------

    private static void checkEventHandleBackfillAndRetrieve() {
        String key = "EventSpiMixinChecks.SYNTH";
        FabricEventRegistry.clear();
        Event<Object> event = FabricEventRegistry.create(key);
        TestSuite.recordCheck(event != null, "回填后的事件句柄非 null");

        Object listener = new Object();
        event.register(listener);
        List<Object> listeners = FabricEventRegistry.listeners(key);
        TestSuite.recordCheck(listeners.size() == 1 && listeners.get(0) == listener,
                "register 后监听器可从中央注册表取回");
        TestSuite.recordCheck(event.invoker() == listener,
                "单监听时 invoker 透传该监听器");

        FabricEventRegistry.clear();
        TestSuite.recordCheck(FabricEventRegistry.listeners(key).isEmpty(),
                "clear 后中央表监听器清空");
    }

    // ---------- 4. ServiceProbe 空 provider 路径不抛裸异常，留痕分类标签 ----------

    private static void checkServiceProbeEmptyNoThrow() {
        List<SynthService> providers = ServiceProbe.loadProviders(
                SynthService.class, EventSpiMixinChecks.class.getClassLoader());
        TestSuite.recordCheck(providers != null && providers.isEmpty(),
                "ServiceProbe 枚举空 provider 返回空列表，不抛裸 NPE/NoSuchElementException");
    }

    // ---------- 4b. ServerLifecycleEvents 七个句柄非 null 且可 register 不抛 NPE ----------

    private static void checkServerLifecycleHandles() {
        FabricEventRegistry.clear();
        List<Event<Object>> handles = List.of(
                ServerLifecycleEvents.SERVER_STARTING,
                ServerLifecycleEvents.SERVER_STARTED,
                ServerLifecycleEvents.SERVER_STOPPING,
                ServerLifecycleEvents.SERVER_STOPPED,
                ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS,
                ServerLifecycleEvents.START_DATA_PACK_RELOAD,
                ServerLifecycleEvents.END_DATA_PACK_RELOAD
        );
        TestSuite.recordCheck(handles.size() == 7, "ServerLifecycleEvents 共 7 个生命周期句柄");
        boolean allNonNull = true;
        for (Event<Object> handle : handles) {
            if (handle == null) {
                allNonNull = false;
            }
        }
        TestSuite.recordCheck(allNonNull, "ServerLifecycleEvents 七个回填句柄全部非 null");

        Object listener = new Object();
        ServerLifecycleEvents.SERVER_STARTED.register(listener);
        TestSuite.recordCheck(
                FabricEventRegistry.listeners("ServerLifecycleEvents.SERVER_STARTED").contains(listener),
                "SERVER_STARTED.register 后监听器可从中央注册表取回");
        FabricEventRegistry.clear();
    }

    // ---------- 5. Mixin JSON 配置：package 拼全限定内部名 + 来源标记 + 翻译 ----------

    private static void checkMixinConfigParse() {
        String json = "{\n"
                + "  \"package\": \"com.weloader.synth.mixin\",\n"
                + "  \"required\": true,\n"
                + "  \"compatibilityLevel\": \"JAVA_17\",\n"
                + "  \"plugin\": \"com.weloader.synth.mixin.SynthMixinConfigPlugin\",\n"
                + "  \"mixins\": [\"MixinCommon\"],\n"
                + "  \"common\": [\"MixinCommonOnly\"],\n"
                + "  \"client\": [\"MixinClientOnly\"]\n"
                + "}";
        MixinConfig config = MixinConfigParser.parse(json);

        TestSuite.recordCheck("com.weloader.synth.mixin".equals(config.packageName()),
                "mixin 配置 package 解析正确: " + config.packageName());
        TestSuite.recordCheck(config.required(), "required 标记解析为 true");
        TestSuite.recordCheck("JAVA_17".equals(config.compatibilityLevel()),
                "compatibilityLevel 解析正确");
        TestSuite.recordCheck("com.weloader.synth.mixin.SynthMixinConfigPlugin".equals(config.plugin()),
                "plugin 解析正确");
        TestSuite.recordCheck(config.entries().size() == 3,
                "mixins/common/client 三条条目全部解析，实际 " + config.entries().size());

        MixinConfig.MixinEntry first = config.entries().get(0);
        TestSuite.recordCheck("com/weloader/synth/mixin/MixinCommon".equals(first.mixinClassName()),
                "package 省略前缀拼全限定并归一化为斜杠内部名: " + first.mixinClassName());
        TestSuite.recordCheck("mixins".equals(first.origin()), "首条来源标记为 mixins");

        boolean commonOrigin = config.entries().stream()
                .anyMatch(e -> "common".equals(e.origin())
                        && "com/weloader/synth/mixin/MixinCommonOnly".equals(e.mixinClassName()));
        boolean clientOrigin = config.entries().stream()
                .anyMatch(e -> "client".equals(e.origin())
                        && "com/weloader/synth/mixin/MixinClientOnly".equals(e.mixinClassName()));
        TestSuite.recordCheck(commonOrigin, "common 条目拼名与来源标记正确");
        TestSuite.recordCheck(clientOrigin, "client 条目拼名与来源标记正确");
    }

    // ---------- 6. Mixin 配置经适配器登记，BindingSnapshot 快照字段正确 ----------

    private static void checkMixinConfigBindingSnapshot() {
        WeaveAdapter adapter = new WeaveAdapter();
        MixinCompatAdapter compat = new MixinCompatAdapter(adapter);

        List<InjectSpecInput> inputs = new ArrayList<>();
        inputs.add(new InjectSpecInput("apply", "()V", "HEAD", null));

        MixinSpec spec = MixinSpecParser.parse(
                "com/weloader/synth/mixin/MixinConfigTarget",
                "com/weloader/synth/TargetPojo", inputs);
        compat.register(spec);

        List<BindingSnapshot> bindings = compat.bindings();
        TestSuite.recordCheck(bindings.size() == 1, "配置规格登记一条绑定快照，实际 " + bindings.size());
        if (bindings.size() == 1) {
            BindingSnapshot snapshot = bindings.get(0);
            TestSuite.recordCheck("com/weloader/synth/TargetPojo".equals(snapshot.targetInternalName()),
                    "快照目标内部名正确: " + snapshot.targetInternalName());
            TestSuite.recordCheck("apply".equals(snapshot.methodName()), "快照方法名正确");
            TestSuite.recordCheck("()V".equals(snapshot.descriptor()), "快照描述符正确");
        }
    }

    private static void deleteRecursively(Path root) throws Exception {
        if (!Files.exists(root)) {
            return;
        }
        Files.walk(root)
                .sorted((a, b) -> b.compareTo(a))
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                        // 临时目录清理失败忽略
                    }
                });
    }
}
