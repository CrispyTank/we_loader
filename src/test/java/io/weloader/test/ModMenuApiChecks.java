package io.weloader.test;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.weloader.compat.fabric.FabricMetadataParser;
import io.weloader.core.compat.modmenu.ModMenuApiRegistry;
import io.weloader.core.resource.DirResourceAccessor;
import io.weloader.mod.ModMetadata;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * ModMenu 门面离线 harness：默认实现语义、注册表登记/查询、上游 1.20.1 签名反射探针、
 * fabric.mod.json {@code jars} 段解析，以及非 ModMenuApi 入口负向判定。
 *
 * <p>离线无头环境不加载真实 MC Screen/Text；界面类型一律 Object 占位，真实界面求值
 * BLOCKED-on-real-MC。不读取真实映射 blob、不联网。</p>
 */
public final class ModMenuApiChecks {

    private ModMenuApiChecks() {
    }

    public static void run() throws Exception {
        ModMenuApiRegistry registry = ModMenuApiRegistry.getInstance();
        registry.clear();
        try {
            checkDefaultImplementation();
            checkRegistryRoundTrip(registry);
            checkReflectionSignatures();
            checkNestedJarsFixture();
            checkNegativePlainClass();
        } finally {
            registry.clear();
        }
    }

    /** 匿名默认实现：空工厂非 null 且 create 返回 null；提供表为空；badge 回调 no-op。 */
    private static void checkDefaultImplementation() {
        ModMenuApi api = new ModMenuApi() {
        };

        ConfigScreenFactory<?> factory = api.getModConfigScreenFactory();
        TestSuite.recordCheck(factory != null, "默认配置工厂非 null");
        TestSuite.recordCheck(factory.create(null) == null, "默认空工厂 create(null) 返回 null");

        Map<String, ConfigScreenFactory<?>> provided = api.getProvidedConfigScreenFactories();
        TestSuite.recordCheck(provided != null && provided.isEmpty(), "默认提供表为空表");

        List<String> badges = new ArrayList<>();
        api.attachModpackBadges(badges::add);
        TestSuite.recordCheck(badges.isEmpty(), "默认 attachModpackBadges 为 no-op，不回调消费者");
    }

    /** 自定义实现经注册表登记：工厂引用一致、parent 留痕、提供表与 badge 列表可查。 */
    private static void checkRegistryRoundTrip(ModMenuApiRegistry registry) {
        List<Object> parents = new ArrayList<>();
        Object sentinel = new Object();
        ConfigScreenFactory<Object> factory = parent -> {
            parents.add(parent);
            return sentinel;
        };

        ModMenuApi api = new ModMenuApi() {
            @Override
            public ConfigScreenFactory<?> getModConfigScreenFactory() {
                return factory;
            }

            @Override
            public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
                Map<String, ConfigScreenFactory<?>> map = new LinkedHashMap<>();
                map.put("some-mod", factory);
                return map;
            }

            @Override
            public void attachModpackBadges(Consumer<String> consumer) {
                consumer.accept("pack-badge");
            }
        };

        registry.register("demo-mod", api);
        TestSuite.recordCheck(registry.size() == 1, "注册表登记一条条目");

        ModMenuApiRegistry.Entry entry = registry.get("demo-mod");
        TestSuite.recordCheck(entry != null, "按 modId 取到登记条目");
        TestSuite.recordCheck(entry.configFactory() == factory, "存表工厂与原工厂引用一致");

        Object parent = new Object();
        Object result = entry.configFactory().create(parent);
        TestSuite.recordCheck(result == sentinel, "工厂 create 返回预期哨兵界面实例");
        TestSuite.recordCheck(parents.size() == 1 && parents.get(0) == parent, "工厂记录到传入的 parent");

        Map<String, ConfigScreenFactory<?>> provided = entry.providedFactories();
        TestSuite.recordCheck(provided.containsKey("some-mod"), "提供表含 some-mod 条目");
        TestSuite.recordCheck(provided.get("some-mod") == factory, "提供表工厂引用一致");

        TestSuite.recordCheck(entry.badges().size() == 1 && "pack-badge".equals(entry.badges().get(0)),
                "badge 列表捕获到传入标识");

        // 便捷查询 getter 与条目一致。
        TestSuite.recordCheck(registry.getConfigFactory("demo-mod") == factory, "getConfigFactory 与条目工厂一致");
        TestSuite.recordCheck(registry.getProvidedFactories("demo-mod").containsKey("some-mod"),
                "getProvidedFactories 返回提供表");
        TestSuite.recordCheck(registry.getBadges("demo-mod").contains("pack-badge"), "getBadges 返回 badge 列表");
        TestSuite.recordCheck(registry.get("missing") == null, "未登记 modId 返回 null");
    }

    /** 反射探针：接口类型、静态工厂方法、默认方法签名与上游 1.20.1 对齐。 */
    private static void checkReflectionSignatures() throws Exception {
        TestSuite.recordCheck(Modifier.isInterface(ModMenuApi.class.getModifiers()), "ModMenuApi 为接口");
        TestSuite.recordCheck(Modifier.isInterface(ConfigScreenFactory.class.getModifiers()),
                "ConfigScreenFactory 为接口");

        Method screen = ModMenuApi.class.getMethod("createModsScreen", Object.class);
        TestSuite.recordCheck(Modifier.isStatic(screen.getModifiers()), "createModsScreen(Object) 为静态方法");

        Method text = ModMenuApi.class.getMethod("createModsButtonText");
        TestSuite.recordCheck(Modifier.isStatic(text.getModifiers()), "createModsButtonText() 为静态方法");

        Method provided = ModMenuApi.class.getMethod("getProvidedConfigScreenFactories");
        TestSuite.recordCheck(provided != null, "getProvidedConfigScreenFactories() 签名存在");

        Method badges = ModMenuApi.class.getMethod("attachModpackBadges", Consumer.class);
        TestSuite.recordCheck(badges != null, "attachModpackBadges(Consumer) 签名存在");
    }

    /** fabric.mod.json {@code jars} 段：对象形态与字符串形态条目均解析进嵌套 jar 列表。 */
    private static void checkNestedJarsFixture() throws Exception {
        Path tmp = Files.createTempDirectory("weloader-modmenu-nested");
        Path mod = Files.createDirectories(tmp.resolve("mod"));
        String json = "{\n"
                + "\"id\":\"nested-demo\",\"version\":\"1.0.0\",\n"
                + "\"jars\":[{\"file\":\"META-INF/jars/lib-a.jar\"},\"META-INF/jars/lib-b.jar\"]\n}";
        Files.writeString(mod.resolve("fabric.mod.json"), json, StandardCharsets.UTF_8);

        ModMetadata m = FabricMetadataParser.parse(new DirResourceAccessor(mod));
        List<String> nested = m.getNestedJars();
        TestSuite.recordCheck(nested.size() == 2, "嵌套 jar 解析为两条，实际 " + nested.size());
        TestSuite.recordCheck(nested.contains("META-INF/jars/lib-a.jar"), "对象形态嵌套 jar 路径保留");
        TestSuite.recordCheck(nested.contains("META-INF/jars/lib-b.jar"), "字符串形态嵌套 jar 路径保留");
    }

    /** 负向判定：未实现 ModMenuApi 的普通类不应被当作 modmenu 入口。 */
    private static void checkNegativePlainClass() {
        TestSuite.recordCheck(!ModMenuApi.class.isAssignableFrom(PlainClass.class),
                "普通类不被当作 ModMenuApi 入口");
    }

    /** 普通夹具类：无 ModMenuApi 实现。 */
    private static final class PlainClass {
    }
}
