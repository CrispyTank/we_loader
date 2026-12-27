package io.weloader.inject.ui;

import io.weloader.core.ActiveLoaderHolder;
import io.weloader.inject.profile.ObfKeys;
import io.weloader.inject.profile.VersionProfile;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.ui.ModMenuI18n;
import io.weloader.ui.ModMenuViewModel;
import io.weloader.ui.ModViewEntry;
import io.weloader.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * 标题屏模组菜单 hook：由 JVM 层 transformer 在标题屏初始化时回调。
 *
 * <p>所有 MC 类型均按 1.20.1 混淆名反射引用；hook 不直接 implements MC 接口，回调对象经
 * {@link Proxy} 生成。反射失败一律隔离记录，不抛到 MC 主线程。</p>
 *
 * <p>入口按钮挂载在标题屏左上角；点击后由 {@link ModMenuPanel} 呈现 Mod Menu 风格双区面板。
 * 二次 {@code init()} 幂等重挂：框架 clearWidgets 清空后，我方挂件按身份补齐，不重复累积。</p>
 */
public final class ModMenuHook {

    /** 按屏实例记录入口按钮，用于二次 init 后幂等重挂。 */
    private static final Map<Object, List<Object>> SCREEN_WIDGETS = new IdentityHashMap<>();

    /** 按屏实例持有面板状态（背景挂件/条目/完成按钮由面板自行管理）。 */
    private static final Map<Object, ModMenuPanel> PANELS = new IdentityHashMap<>();

    /**
     * E2E 自检开关：系统属性 {@code weloader.e2e.openMenu=true} 时，挂载入口按钮后直接打开面板
     * （无头环境下用于列表证据截图；缺省 false，不进入生产默认行为）。
     */
    private static final String E2E_OPEN_MENU = "weloader.e2e.openMenu";

    private ModMenuHook() {
    }

    private static VersionProfile profile() {
        return VersionProfiles.active();
    }

    private static Class<?> loadClass(String clsKey) throws ClassNotFoundException {
        String obf = profile().cls(clsKey);
        if (obf == null) {
            throw new ClassNotFoundException("版本描述缺失类: " + clsKey);
        }
        return Class.forName(obf);
    }

    /**
     * 标题屏初始化回调：在标题屏左上挂载「模组」入口按钮。
     *
     * @param screenRef 标题屏实例（Object 形态，避免直接引用 MC 类型）
     */
    public static void onTitleScreenInit(Object screenRef) {
        if (screenRef == null) {
            return;
        }
        synchronized (SCREEN_WIDGETS) {
            List<Object> ours = SCREEN_WIDGETS.computeIfAbsent(screenRef, k -> new ArrayList<>());
            try {
                List<?> n = renderables(screenRef);
                if (ours.isEmpty() || !n.contains(ours.get(0))) {
                    Object button = buildButton(10, 10, 120, 20, i18n(screenRef, "menu.entry"),
                            entryPressProxy(screenRef));
                    addWidget(screenRef, button);
                    ours.add(button);
                    Log.info("模组入口按钮已挂载到标题屏（screenClass=" + screenRef.getClass().getName() + "）");
                }
                if (Boolean.getBoolean(E2E_OPEN_MENU)) {
                    openPanel(screenRef);
                }
            } catch (Throwable t) {
                Log.error("模组入口按钮挂载失败: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
    }

    /**
     * 入口按钮按下回调：打开（或复用）当前屏的模组面板。
     *
     * @param screenRef 标题屏实例
     */
    public static void onModMenuPressed(Object screenRef) {
        openPanel(screenRef);
    }

    private static void openPanel(Object screenRef) {
        synchronized (PANELS) {
            try {
                // 已关闭的旧面板直接丢弃，避免残留旧状态；重开生成全新面板。
                ModMenuPanel existing = PANELS.get(screenRef);
                if (existing != null && !existing.isOpen()) {
                    PANELS.remove(screenRef);
                    existing = null;
                }
                List<ModViewEntry> entries = ModMenuViewModel.build(ActiveLoaderHolder.getContainers());
                ModMenuPanel panel = PANELS.computeIfAbsent(screenRef,
                        k -> ModMenuPanel.of(k, entries));
                if (!panel.isOpen()) {
                    panel.open();
                }
            } catch (Throwable t) {
                Log.error("模组面板打开失败: " + rootCause(t));
            }
        }
    }

    /** 面板关闭后由面板回调，从持有表摘除，确保重开不累积旧实例。 */
    static void releasePanel(Object screenRef) {
        synchronized (PANELS) {
            PANELS.remove(screenRef);
        }
    }

    private static String i18n(Object screenRef, String key) {
        String locale = currentLocale(screenRef);
        return ModMenuI18n.resolve(locale, key);
    }

    private static String currentLocale(Object screenRef) {
        try {
            Object mc = readField(loadClass(ObfKeys.SCREEN), screenRef,
                    profile().fld(ObfKeys.FIELD_SCREEN_MC));
            if (mc == null) {
                return ModMenuI18n.FALLBACK;
            }
            Object lang = readField(mc.getClass(), mc, profile().fld(ObfKeys.FIELD_MC_LANGUAGE));
            if (lang == null) {
                return ModMenuI18n.FALLBACK;
            }
            Method locale = lang.getClass().getDeclaredMethod(profile().mtd(ObfKeys.METHOD_LANG_LOCALE));
            locale.setAccessible(true);
            Object code = locale.invoke(lang);
            return code == null ? ModMenuI18n.FALLBACK : String.valueOf(code);
        } catch (Throwable t) {
            return ModMenuI18n.FALLBACK;
        }
    }

    private static Object entryPressProxy(Object screenRef) {
        Class<?> onPressCls;
        try {
            onPressCls = loadClass(ObfKeys.BUTTON_ON_PRESS);
        } catch (Throwable e) {
            Log.error("onPress 接口解析失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return null;
        }
        InvocationHandler handler = (proxy, method, args) -> {
            String name = method == null ? "<null>" : method.getName();
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == (args == null ? null : args[0]);
            }
            if ("toString".equals(name)) {
                return "weloader-entry-proxy";
            }
            if ("onPress".equals(name)) {
                onModMenuPressed(screenRef);
            }
            Class<?> rt = method.getReturnType();
            if (rt == boolean.class) {
                return false;
            }
            if (rt == int.class || rt == long.class || rt == short.class || rt == byte.class) {
                return 0;
            }
            if (rt == float.class || rt == double.class) {
                return 0F;
            }
            return null;
        };
        return Proxy.newProxyInstance(onPressCls.getClassLoader(), new Class<?>[]{onPressCls}, handler);
    }

    private static Object buildButton(int x, int y, int width, int height, String labelText,
                                      Object onPress) throws ReflectiveOperationException {
        Class<?> buttonCls = loadClass(ObfKeys.BUTTON);
        Class<?> onPressCls = loadClass(ObfKeys.BUTTON_ON_PRESS);
        Class<?> narrationCls = loadClass(ObfKeys.BUTTON_NARRATION);
        Object narration = defaultNarration(buttonCls);
        Object label = componentLiteral(labelText);
        Constructor<?> ctor = buttonCls.getDeclaredConstructor(int.class, int.class, int.class, int.class,
                loadClass(ObfKeys.COMPONENT), onPressCls, narrationCls);
        ctor.setAccessible(true);
        return ctor.newInstance(x, y, width, height, label, onPress, narration);
    }

    private static Object componentLiteral(String text) throws ReflectiveOperationException {
        Class<?> componentCls = loadClass(ObfKeys.COMPONENT);
        Method literal = componentCls.getDeclaredMethod(profile().mtd(ObfKeys.METHOD_COMPONENT_LITERAL), String.class);
        literal.setAccessible(true);
        return literal.invoke(null, text);
    }

    private static Object defaultNarration(Class<?> buttonCls) throws ReflectiveOperationException {
        Field field = buttonCls.getDeclaredField(profile().fld(ObfKeys.FIELD_BUTTON_DEFAULT_NARRATION));
        field.setAccessible(true);
        return field.get(null);
    }

    private static void addWidget(Object screenRef, Object widget) throws ReflectiveOperationException {
        Method addWidget = resolveAddWidgetMethod();
        addWidget.invoke(screenRef, widget);
    }

    private static List<?> renderables(Object screen) throws ReflectiveOperationException {
        Class<?> euq = screen.getClass().getSuperclass();
        return (List<?>) readField(euq, screen, profile().fld(ObfKeys.FIELD_SCREEN_RENDERABLES));
    }

    private static String rootCause(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null) {
            c = c.getCause();
        }
        return c.getClass().getName() + ": " + c.getMessage();
    }

    private static Object readField(Class<?> euq, Object self, String name) throws ReflectiveOperationException {
        Field f = euq.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(self);
    }

    /**
     * 解析 Screen 基类（{@code euq}）上的 {@code addRenderableWidget}（混淆名 {@code d}，
     * 泛型擦除后单参数 {@code eqt}）。不能沿具体标题屏类自底向上按方法名查找，以免误中标题屏
     * 私有 {@code d(epi)} 导航回调。
     */
    private static Method resolveAddWidgetMethod() throws ReflectiveOperationException {
        Class<?> screenCls = loadClass(ObfKeys.SCREEN);
        Class<?> widgetListener = loadClass(ObfKeys.WIDGET_LISTENER);
        Method method = screenCls.getDeclaredMethod(profile().mtd(ObfKeys.METHOD_SCREEN_ADD_WIDGET), widgetListener);
        method.setAccessible(true);
        return method;
    }
}
