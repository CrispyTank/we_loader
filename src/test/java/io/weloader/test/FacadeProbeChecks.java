package io.weloader.test;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.weloader.resolve.FacadeClassRegistry;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * 提供面门面离线探针：ModMenu API 门面对象模型可加载、可反射解析；FacadeClassRegistry
 * 把门面前缀归类为提供面，非门面类不被误判。MC Screen 类型缺席，参数/返回以 Object 占位，
 * 真实界面求值仍为 BLOCKED-on-real-MC。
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
        TestSuite.recordCheck(Modifier.isInterface(ModConfigScreenFactory.class.getModifiers()),
                "ModConfigScreenFactory 为接口");

        TestSuite.recordCheck(ConfigScreenFactory.class.isAssignableFrom(ModConfigScreenFactory.class),
                "ModConfigScreenFactory 继承 ConfigScreenFactory");

        ModConfigScreenFactory<?> empty = ModConfigScreenFactory.empty();
        TestSuite.recordCheck(empty != null, "ModConfigScreenFactory.empty() 返回非空工厂");
        TestSuite.recordCheck(empty instanceof ModConfigScreenFactory, "empty() 工厂类型正确");
        TestSuite.recordCheck(empty.create(null) == null, "空工厂 create 占位返回 null（MC 界面边界）");

        Method createScreen;
        try {
            createScreen = ConfigScreenFactory.class.getMethod("createScreen", Object.class);
            TestSuite.recordCheck(true, "ConfigScreenFactory.createScreen(Object) 签名存在");
        } catch (NoSuchMethodException e) {
            TestSuite.recordCheck(false, "ConfigScreenFactory.createScreen(Object) 签名存在: " + e.getMessage());
        }

        Method create;
        try {
            create = ModConfigScreenFactory.class.getMethod("create", Object.class);
            TestSuite.recordCheck(true, "ModConfigScreenFactory.create(Object) 签名存在");
        } catch (NoSuchMethodException e) {
            TestSuite.recordCheck(false, "ModConfigScreenFactory.create(Object) 签名存在: " + e.getMessage());
        }

        // 自研默认实现：空工厂委托到 create，不抛异常。
        TestSuite.recordCheck(empty.createScreen(null) == null, "空工厂 createScreen 委托 create 返回 null");

        ModMenuApi api = new ModMenuApi() {
        };
        TestSuite.recordCheck(api.getModConfigScreenFactory() != null,
                "ModMenuApi 默认配置工厂为空工厂");
        TestSuite.recordCheck("".equals(api.getConfigId()), "ModMenuApi 默认 configId 为空串");
    }
}
