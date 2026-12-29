package io.weloader.test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Fabric API / NeoForge 客户端事件与 deprecated 门面断言（分包）。
 *
 * <p>本轮 B2 收口：79 个 NeoForge 客户端事件壳 + 45 个 Fabric deprecated 旧版回调壳。
 * 无头 harness 不可触发真实 MC 渲染/输入/音频/客户端回调，此处仅断言类可加载、继承链、
 * 可取消/ModBus 标记、嵌套类型、枚举常量与 {@code @Deprecated} 保留；MC 求值标 BLOCKED-on-real-MC。</p>
 */
public final class FapiChecks {
    private FapiChecks() {
    }

    private static final String ICANC = "net.neoforged.bus.api.ICancellableEvent";
    private static final String IMODBUS = "net.neoforged.fml.IModBusEvent";

    private static Class<?> load(String fqn) {
        try {
            return Class.forName(fqn);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void checkLoad(String fqn) {
        TestSuite.recordCheck(load(fqn) != null, "门面可加载: " + fqn);
    }

    private static boolean superChain(Class<?> c, String simple) {
        while (c != null) {
            if (c.getSimpleName().equals(simple)) {
                return true;
            }
            c = c.getSuperclass();
        }
        return false;
    }

    private static boolean hasInterface(Class<?> c, String fqn) {
        Set<Class<?>> seen = new HashSet<>();
        while (c != null && seen.add(c)) {
            for (Class<?> i : c.getInterfaces()) {
                if (i.getName().equals(fqn)) {
                    return true;
                }
            }
            c = c.getSuperclass();
        }
        return false;
    }

    private static Class<?> nested(Class<?> outer, String name) {
        if (outer == null) {
            return null;
        }
        for (Class<?> n : outer.getDeclaredClasses()) {
            if (n.getSimpleName().equals(name)) {
                return n;
            }
        }
        return null;
    }

    private static boolean hasField(Class<?> c, String name) {
        if (c == null) {
            return false;
        }
        try {
            c.getDeclaredField(name);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }

    public static void run() {
        checkNeoClientEvents();
        checkFabricDeprecated();
        checkLoaderApi();
    }

    private static boolean hasMethod(Class<?> c, String name) {
        if (c == null) {
            return false;
        }
        for (java.lang.reflect.Method m : c.getMethods()) {
            if (m.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    // ---------- NeoForge 客户端事件 ----------

    private static void checkNeoClientEvents() {
        String base = "net.neoforged.neoforge.client.event.";

        Class<?> tick = load(base + "ClientTickEvent");
        checkLoad(base + "ClientTickEvent");
        TestSuite.recordCheck(tick != null && nested(tick, "Pre") != null && nested(tick, "Post") != null,
                "ClientTickEvent 嵌套 Pre/Post 存在");

        Class<?> living = load(base + "RenderLivingEvent");
        Class<?> livingPre = nested(living, "Pre");
        TestSuite.recordCheck(livingPre != null && superChain(livingPre, "RenderLivingEvent"),
                "RenderLivingEvent.Pre 继承 RenderLivingEvent");
        TestSuite.recordCheck(livingPre != null && hasInterface(livingPre, ICANC),
                "RenderLivingEvent.Pre 标记 ICancellableEvent");

        Class<?> player = load(base + "RenderPlayerEvent");
        TestSuite.recordCheck(player != null && superChain(player, "RenderLivingEvent"),
                "RenderPlayerEvent 继承 RenderLivingEvent");

        Class<?> screen = load(base + "ScreenEvent");
        TestSuite.recordCheck(screen != null && nested(screen, "Init") != null && nested(screen, "Render") != null,
                "ScreenEvent 嵌套 Init/Render 存在");
        Class<?> opening = nested(screen, "Opening");
        TestSuite.recordCheck(opening != null && hasInterface(opening, ICANC),
                "ScreenEvent.Opening 可取消");

        Class<?> pressed = nested(screen, "MouseButtonPressed");
        Class<?> pressedPost = pressed == null ? null : nested(pressed, "Post");
        Class<?> result = pressedPost == null ? null : nested(pressedPost, "Result");
        TestSuite.recordCheck(result != null && result.isEnum(), "ScreenEvent.MouseButtonPressed.Post.Result 为枚举");
        if (result != null) {
            Set<String> consts = new HashSet<>();
            for (Object o : result.getEnumConstants()) {
                consts.add(o.toString());
            }
            TestSuite.recordCheck(consts.containsAll(Arrays.asList("FORCE_HANDLED", "DEFAULT", "FORCE_UNHANDLED")),
                    "Result 枚举常量 FORCE_HANDLED/DEFAULT/FORCE_UNHANDLED 齐全");
        }

        Class<?> overlay = load(base + "RenderBlockScreenEffectEvent");
        Class<?> overlayType = nested(overlay, "OverlayType");
        TestSuite.recordCheck(overlayType != null && overlayType.isEnum(), "OverlayType 为枚举");
        if (overlayType != null) {
            Set<String> consts = new HashSet<>();
            for (Object o : overlayType.getEnumConstants()) {
                consts.add(o.toString());
            }
            TestSuite.recordCheck(consts.containsAll(Arrays.asList("FIRE", "BLOCK", "WATER")),
                    "OverlayType 枚举常量 FIRE/BLOCK/WATER 齐全");
        }

        Class<?> sound = load(base + "sound.SoundEvent");
        Class<?> source = load(base + "sound.PlaySoundSourceEvent");
        TestSuite.recordCheck(sound != null && source != null, "sound 事件壳可加载");
        TestSuite.recordCheck(source != null && superChain(source, "SoundSourceEvent"),
                "PlaySoundSourceEvent 继承 SoundEvent.SoundSourceEvent");

        Class<?> er = load(base + "EntityRenderersEvent");
        TestSuite.recordCheck(er != null && hasInterface(er, IMODBUS), "EntityRenderersEvent 标记 IModBusEvent");
        Class<?> km = load(base + "RegisterKeyMappingsEvent");
        TestSuite.recordCheck(km != null && hasInterface(km, IMODBUS), "RegisterKeyMappingsEvent 标记 IModBusEvent");

        Class<?> chat = load(base + "ClientChatEvent");
        TestSuite.recordCheck(chat != null && hasInterface(chat, ICANC), "ClientChatEvent 可取消");
        Class<?> music = load(base + "SelectMusicEvent");
        TestSuite.recordCheck(music != null && hasInterface(music, ICANC), "SelectMusicEvent 可取消");

        Class<?> stage = load(base + "RenderLevelStageEvent");
        TestSuite.recordCheck(stage != null && nested(stage, "AfterLevel") != null,
                "RenderLevelStageEvent 嵌套 AfterLevel 存在");

        Class<?> received = load(base + "ClientChatReceivedEvent");
        TestSuite.recordCheck(received != null && nested(received, "Player") != null && nested(received, "System") != null,
                "ClientChatReceivedEvent 嵌套 Player/System 存在");
    }

    // ---------- Fabric deprecated 旧版回调 ----------

    private static void checkFabricDeprecated() {
        String n = "net.fabricmc.fabric.api.";

        Class<?> packetRegistry = load(n + "network.PacketRegistry");
        checkLoad(n + "network.PacketRegistry");
        TestSuite.recordCheck(packetRegistry != null && packetRegistry.isInterface(), "PacketRegistry 为接口");
        TestSuite.recordCheck(packetRegistry != null && packetRegistry.isAnnotationPresent(Deprecated.class),
                "PacketRegistry 保留 @Deprecated");

        Class<?> consumer = load(n + "network.PacketConsumer");
        TestSuite.recordCheck(consumer != null && consumer.isAnnotationPresent(Deprecated.class),
                "PacketConsumer 保留 @Deprecated");

        Class<?> loot = load(n + "loot.v1.event.LootTableLoadingCallback");
        TestSuite.recordCheck(loot != null && loot.isAnnotationPresent(Deprecated.class),
                "LootTableLoadingCallback 保留 @Deprecated");
        TestSuite.recordCheck(loot != null && nested(loot, "LootTableSetter") != null,
                "LootTableLoadingCallback 嵌套 LootTableSetter 存在");
        TestSuite.recordCheck(loot != null && hasField(loot, "EVENT"), "LootTableLoadingCallback 保留 EVENT 字段");

        Class<?> factory = load(n + "container.ContainerFactory");
        TestSuite.recordCheck(factory != null && factory.isInterface(), "ContainerFactory 为接口");

        Class<?> commandRegistry = load(n + "registry.CommandRegistry");
        TestSuite.recordCheck(commandRegistry != null && hasField(commandRegistry, "INSTANCE"),
                "CommandRegistry 保留 INSTANCE 字段");

        Class<?> serverStart = load(n + "event.server.ServerStartCallback");
        TestSuite.recordCheck(serverStart != null && serverStart.isAnnotationPresent(Deprecated.class),
                "ServerStartCallback 保留 @Deprecated");

        Class<?> screenFactory = load(n + "client.screen.ContainerScreenFactory");
        TestSuite.recordCheck(screenFactory != null, "ContainerScreenFactory 可加载");
    }

    // ---------- Fabric Loader API 门面 ----------

    private static void checkLoaderApi() {
        String fqn = "net.fabricmc.loader.api.MappingResolver";
        Class<?> resolver = load(fqn);
        checkLoad(fqn);
        TestSuite.recordCheck(resolver != null && resolver.isInterface(), "MappingResolver 为接口");
        TestSuite.recordCheck(resolver != null
                && hasMethod(resolver, "getNamespaces")
                && hasMethod(resolver, "getCurrentRuntimeNamespace")
                && hasMethod(resolver, "mapClassName")
                && hasMethod(resolver, "unmapClassName")
                && hasMethod(resolver, "mapFieldName")
                && hasMethod(resolver, "mapMethodName"),
                "MappingResolver 六个映射访问器齐全");
        TestSuite.recordCheck(resolver != null && hasField(resolver, "EMPTY"), "MappingResolver 保留 EMPTY 占位");
    }
}
