package io.weloader.inject.ui;

import io.weloader.ui.ModViewEntry;
import io.weloader.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * Mod Menu 风格双区面板（左列表 / 右详情 / 完成按钮）。
 *
 * <p>加载器类跑在 agent/系统类加载器，不能编译继承 MC 类的子类；面板以「反射 + Proxy」实现：
 * 背景/列表/详情由一个实现 {@code eqh}（Renderable）+ {@code eqt}（输入监听）的 Proxy 叠加挂件
 * 绘制并命中测试，完成按钮复用现有 vanilla {@code epi}。所有 MC 类型按 1.20.1 混淆名反射引用。</p>
 *
 * <p>映射（javap 核实）：Screen {@code euq}（字段 {@code i:eov} 字体、{@code g:int} 宽、{@code h:int} 高）；
 * Renderable {@code eqh}（{@code a(eox,int,int,float)}）；GuiGraphics {@code eox}（fill
 * {@code a(int,int,int,int,int)}、drawString {@code a(eov,sw,int,int,int)}）；Font {@code eov}（{@code b(String)} 宽）；
 * Component {@code sw}（{@code b(String)} 字面量）。</p>
 */
final class ModMenuPanel {

    private static final String SCREEN = "euq";
    private static final String RENDERABLE = "eqh";
    private static final String WIDGET_LISTENER = "eqt";
    private static final String NARRATE = "esn";
    private static final String COMPONENT = "sw";
    private static final String FONT_FIELD = "i";

    // 面板配色（ARGB）
    private static final int COLOR_DIM = 0x90000000;
    private static final int COLOR_PANEL = 0xFF1E1E1E;
    private static final int COLOR_ROW = 0xFF2E2E2E;
    private static final int COLOR_SELECTED = 0xFF555555;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_SECONDARY = 0xFFB0B0B0;

    private static final int ROW_H = 24;
    private static final int PAD = 12;

    private final Object screen;
    private final List<ModViewEntry> entries;
    private final List<Object> widgets = new ArrayList<>();
    private final List<Object> hiddenVanilla = new ArrayList<>();
    private int selected = 0;
    private boolean open = false;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int listX;
    private int listW;
    private int detailX;
    private int detailW;

    private ModMenuPanel(Object screen, List<ModViewEntry> entries) {
        this.screen = screen;
        this.entries = entries;
    }

    static ModMenuPanel of(Object screen, List<ModViewEntry> entries) {
        return new ModMenuPanel(screen, entries);
    }

    boolean isOpen() {
        return open;
    }

    int getSelected() {
        return selected;
    }

    /**
     * 打开面板：按当前屏宽高计算布局，叠加背景绘制挂件与完成按钮。
     */
    void open() throws ReflectiveOperationException {
        int sw = screenIntField(screen, "g");
        int sh = screenIntField(screen, "h");
        if (sw <= 0) {
            sw = 427;
        }
        if (sh <= 0) {
            sh = 240;
        }
        panelX = PAD;
        panelY = 18;
        panelW = sw - PAD * 2;
        panelH = sh - 36;
        int mid = panelX + panelW / 2;
        listX = panelX + PAD;
        listW = panelW / 2 - PAD - 6;
        detailX = mid + 6;
        detailW = panelW / 2 - PAD - 6;

        Object background = Proxy.newProxyInstance(
                ModMenuPanel.class.getClassLoader(),
                new Class<?>[]{loadClass(RENDERABLE), loadClass(WIDGET_LISTENER), loadClass(NARRATE)},
                new BackgroundHandler());
        addWidget(background);
        widgets.add(background);

        Object done = buildButton(mid - 60, panelY + panelH - 28, 120, 20, "完成", onPressProxy(-1));
        addWidget(done);
        widgets.add(done);

        hideVanillaButtons();
        open = true;
        Log.info("模组面板已打开，条目 " + entries.size() + "，选中 " + selected);
    }

    void select(int index) {
        if (index >= 0 && index < entries.size()) {
            selected = index;
        }
    }

    /**
     * 关闭面板：从屏幕三表移除全部我方挂件。
     */
    private void hideVanillaButtons() throws ReflectiveOperationException {
        Class<?> euq = loadClass(SCREEN);
        Field n = euq.getDeclaredField("n");
        n.setAccessible(true);
        List<?> list = (List<?>) n.get(screen);
        Class<?> buttonCls = loadClass("epi");
        Field visibleField = loadClass("epf").getDeclaredField("s");
        visibleField.setAccessible(true);
        for (Object w : list) {
            if (w == null || widgets.contains(w) || !buttonCls.isInstance(w)) {
                continue;
            }
            if (visibleField.getBoolean(w)) {
                visibleField.setBoolean(w, false);
                hiddenVanilla.add(w);
            }
        }
    }

    private void restoreVanillaButtons() {
        try {
            Field visibleField = loadClass("epf").getDeclaredField("s");
            visibleField.setAccessible(true);
            for (Object w : hiddenVanilla) {
                visibleField.setBoolean(w, true);
            }
        } catch (Throwable t) {
            Log.error("恢复原生按钮失败: " + rootCause(t));
        }
        hiddenVanilla.clear();
    }

    void close() {
        open = false;
        restoreVanillaButtons();
        try {
            Method remove = resolveRemoveMethod();
            for (Object w : widgets) {
                remove.invoke(screen, w);
            }
        } catch (Throwable t) {
            Log.error("关闭模组面板失败: " + rootCause(t));
        }
        widgets.clear();
    }

    private Object onPressProxy(int index) {
        Class<?> onPressCls;
        try {
            onPressCls = loadClass("epi$c");
        } catch (Throwable e) {
            Log.error("onPress 接口解析失败: " + e.getClass().getSimpleName());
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
                return "weloader-panel-proxy";
            }
            if ("onPress".equals(name)) {
                if (index < 0) {
                    close();
                    Log.info("完成按钮按下，关闭模组面板");
                } else {
                    select(index);
                    Log.info("选中模组条目: " + entries.get(index).getName());
                }
            }
            return defaultValue(method.getReturnType());
        };
        return Proxy.newProxyInstance(onPressCls.getClassLoader(), new Class<?>[]{onPressCls}, handler);
    }

    /**
     * 背景/列表/详情绘制 Proxy：实现 {@code eqh} 渲染与 {@code eqt} 点击命中测试。
     */
    private final class BackgroundHandler implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method == null ? "<null>" : method.getName();
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == (args == null ? null : args[0]);
            }
            if ("toString".equals(name)) {
                return "weloader-panel-background";
            }
            if ("a".equals(name) && args != null && args.length == 4) {
                render(args[0]);
                return defaultValue(method.getReturnType());
            }
            // 点击命中：eqt.a(double mouseX, double mouseY, int button)
            if ("a".equals(name) && args != null && args.length == 3) {
                double mx = (Double) args[0];
                double my = (Double) args[1];
                click((int) mx, (int) my);
                return defaultValue(method.getReturnType());
            }
            return defaultValue(method.getReturnType());
        }
    }

    private void click(int mx, int my) {
        if (!open) {
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            int ry = panelY + 34 + i * ROW_H;
            if (mx >= listX && mx <= listX + listW && my >= ry && my <= ry + ROW_H - 2) {
                select(i);
                Log.info("选中模组条目: " + entries.get(i).getName());
                return;
            }
        }
    }

    private void render(Object graphics) {
        if (!open) {
            return;
        }
        try {
            Class<?> euq = loadClass(SCREEN);
            Object font = readField(euq, screen, FONT_FIELD);
            Method fill = loadClass("eox").getDeclaredMethod("a", int.class, int.class, int.class, int.class, int.class);
            // 左对齐绘制：eox 的 a(eov,sw,III) 是水平居中变体（x 减字宽一半），左对齐须走 b(eov,sw,III)。
            Method draw = loadClass("eox").getDeclaredMethod("b", loadClass("eov"), loadClass(COMPONENT),
                    int.class, int.class, int.class);
            Method literal = loadClass(COMPONENT).getDeclaredMethod("b", String.class);
            Method width = loadClass("eov").getDeclaredMethod("b", String.class);

            int g = screenIntField(screen, "g");
            int h = screenIntField(screen, "h");
            fill.invoke(graphics, 0, 0, g, h, COLOR_DIM);
            fill.invoke(graphics, panelX, panelY, panelX + panelW, panelY + panelH, COLOR_PANEL);

            String title = "已安装模组 (" + entries.size() + ")";
            draw.invoke(graphics, font, literal.invoke(null, title), panelX + PAD, panelY + 10, COLOR_TEXT);

            // 左侧条目列表
            for (int i = 0; i < entries.size(); i++) {
                int ry = panelY + 34 + i * ROW_H;
                int color = i == selected ? COLOR_SELECTED : COLOR_ROW;
                fill.invoke(graphics, listX, ry, listX + listW, ry + ROW_H - 2, color);
                ModViewEntry e = entries.get(i);
                draw.invoke(graphics, font, literal.invoke(null, e.getName() + "  v" + e.getVersion()),
                        listX + 6, ry + 7, COLOR_TEXT);
            }

            // 右侧详情
            ModViewEntry sel = entries.get(selected);
            int dx = detailX;
            int dy = panelY + 34;
            fill.invoke(graphics, dx, dy, dx + 32, dy + 32, COLOR_ROW);
            draw.invoke(graphics, font, literal.invoke(null, sel.getName()), dx + 42, dy + 2, COLOR_TEXT);
            draw.invoke(graphics, font, literal.invoke(null, "版本 " + sel.getVersion()), dx + 42, dy + 14, COLOR_SECONDARY);
            draw.invoke(graphics, font, literal.invoke(null, "作者 " + sel.getAuthors()), dx, dy + 44, COLOR_SECONDARY);
            draw.invoke(graphics, font, literal.invoke(null, "来源 " + sel.getSourceLabel()), dx, dy + 58, COLOR_SECONDARY);

            List<String> descLines = wrap(sel.getDescription(), detailW, font, width);
            int ly = dy + 78;
            for (String line : descLines) {
                if (ly > panelY + panelH - 36) {
                    break;
                }
                draw.invoke(graphics, font, literal.invoke(null, line), dx, ly, COLOR_SECONDARY);
                ly += 12;
            }
        } catch (Throwable t) {
            Log.error("面板渲染失败: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    private List<String> wrap(String text, int maxW, Object font, Method width) throws ReflectiveOperationException {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty() || "—".equals(text)) {
            lines.add("—");
            return lines;
        }
        String cur = "";
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String trial = cur + c;
            int w = (Integer) width.invoke(font, trial);
            if (!cur.isEmpty() && w > maxW) {
                lines.add(cur);
                cur = String.valueOf(c);
            } else {
                cur = trial;
            }
        }
        if (!cur.isEmpty()) {
            lines.add(cur);
        }
        if (lines.isEmpty()) {
            lines.add("—");
        }
        return lines;
    }

    // ===== 反射辅助 =====

    private Object buildButton(int x, int y, int w, int h, String label, Object onPress)
            throws ReflectiveOperationException {
        Class<?> buttonCls = loadClass("epi");
        Class<?> onPressCls = loadClass("epi$c");
        Class<?> narrationCls = loadClass("epi$b");
        Object narration = defaultNarration(buttonCls);
        Object labelComp = loadClass(COMPONENT).getDeclaredMethod("b", String.class).invoke(null, label);
        java.lang.reflect.Constructor<?> ctor = buttonCls.getDeclaredConstructor(
                int.class, int.class, int.class, int.class,
                loadClass(COMPONENT), onPressCls, narrationCls);
        ctor.setAccessible(true);
        return ctor.newInstance(x, y, w, h, labelComp, onPress, narration);
    }

    private Object defaultNarration(Class<?> buttonCls) throws ReflectiveOperationException {
        Field field = buttonCls.getDeclaredField("x");
        field.setAccessible(true);
        return field.get(null);
    }

    private void addWidget(Object widget) throws ReflectiveOperationException {
        Method m = loadClass(SCREEN).getDeclaredMethod("d", loadClass(WIDGET_LISTENER));
        m.setAccessible(true);
        m.invoke(screen, widget);
    }

    private Method resolveRemoveMethod() throws ReflectiveOperationException {
        Method m = loadClass(SCREEN).getDeclaredMethod("f", loadClass(WIDGET_LISTENER));
        m.setAccessible(true);
        return m;
    }

    private Object readField(Class<?> euq, Object self, String name) throws ReflectiveOperationException {
        Field f = euq.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(self);
    }

    private int screenIntField(Object screen, String name) {
        try {
            Class<?> euq = loadClass(SCREEN);
            Field f = euq.getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(screen);
        } catch (Throwable t) {
            return 0;
        }
    }

    private static Object defaultValue(Class<?> rt) {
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
    }

    private static String rootCause(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null) {
            c = c.getCause();
        }
        return c.getClass().getName() + ": " + c.getMessage();
    }

    private static Class<?> loadClass(String name) throws ClassNotFoundException {
        return Class.forName(name);
    }
}
