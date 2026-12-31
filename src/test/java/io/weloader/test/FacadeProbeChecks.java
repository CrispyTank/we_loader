package io.weloader.test;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.weloader.resolve.FacadeClassRegistry;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * 提供面门面离线探针：ModMenu API 门面对象模型可加载、可反射解析；FacadeClassRegistry
 * 把门面前缀归类为提供面，非门面类不被误判。MC Screen/Text 类型缺席，参数/返回以 Object 占位，
 * 真实界面求值仍为 BLOCKED-on-real-MC。签名按上游分支 1.20.1 实际定义核对。
 */
public final class FacadeProbeChecks {

    private FacadeProbeChecks() {
    }

    public static void run() {
        checkPrefixClassification();
        checkModMenuFacadeModel();
    }

    private static void checkPrefixClassification() {
        TestSuite.recordCheck(FacadeClassRegistry.isProvidedFacadeClass(
                "com.terraformersmc.modmenu.api.ModMenuApi"), "ModMenu 门面包归类为提供面");
        TestSuite.recordCheck(FacadeClassRegistry.isProvidedFacadeClass(
                "net.fabricmc.fabric.api.event.EventFactory"), "Fabric API 门面包归类为提供面");
        TestSuite.recordCheck(FacadeClassRegistry.isProvidedFacadeClass(
                "net.fabricmc.loader.api.metadata.ModMetadata"), "Fabric loader 门面包归类为提供面");
        TestSuite.recordCheck(FacadeClassRegistry.isProvidedFacadeClass(
                "net.neoforged.bus.api.Event"), "NeoForge bus 门面包归类为提供面");
        TestSuite.recordCheck(FacadeClassRegistry.isProvidedFacadeClass(
                "net.neoforged.neoforge.event.level.LevelEvent"), "NeoForge 事件门面包归类为提供面");
        TestSuite.recordCheck(!FacadeClassRegistry.isProvidedFacadeClass("ghost.Missing"),
                "非门面类不被误判为提供面");
        TestSuite.recordCheck(!FacadeClassRegistry.isProvidedFacadeClass("net.minecraft.class_1865"),
                "真实 MC 类名不被归为门面");
        TestSuite.recordCheck(!FacadeClassRegistry.isProvidedFacadeClass(null), "null 类名返回 false");
        TestSuite.recordCheck(!FacadeClassRegistry.isProvidedFacadeClass("   "), "空白类名返回 false");
    }

    private static void checkModMenuFacadeModel() {
        TestSuite.recordCheck(Modifier.isInterface(ModMenuApi.class.getModifiers()), "ModMenuApi 为接口");
        TestSuite.recordCheck(Modifier.isInterface(ConfigScreenFactory.class.getModifiers()), "ConfigScreenFactory 为接口");

        Method create;
        try {
            create = ConfigScreenFactory.class.getMethod("create", Object.class);
            TestSuite.recordCheck(true, "ConfigScreenFactory.create(Object) 签名存在");
        } catch (NoSuchMethodException e) {
            TestSuite.recordCheck(false, "ConfigScreenFactory.create(Object) 签名存在: " + e.getMessage());
        }

        ModMenuApi api = new ModMenuApi() {
        };
        TestSuite.recordCheck(api.getModConfigScreenFactory() != null,
                "ModMenuApi 默认配置工厂为空工厂（非 null）");
        TestSuite.recordCheck(api.getProvidedConfigScreenFactories() != null
                && api.getProvidedConfigScreenFactories().isEmpty(),
                "ModMenuApi 默认提供表为空表");

        // 上游 1.20.1 无 getConfigId()：负向探针确认该臆造方法已移除。
        boolean hasConfigId = false;
        for (Method m : ModMenuApi.class.getMethods()) {
            if ("getConfigId".equals(m.getName())) {
                hasConfigId = true;
            }
        }
        TestSuite.recordCheck(!hasConfigId, "ModMenuApi 不含上游不存在的 getConfigId()");
    }
}
