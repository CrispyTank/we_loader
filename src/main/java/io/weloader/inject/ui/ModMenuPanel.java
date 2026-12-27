package io.weloader.inject.ui;

import io.weloader.inject.profile.ObfKeys;
import io.weloader.inject.profile.VersionProfile;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.ui.ModMenuI18n;
import io.weloader.ui.ModViewEntry;
import io.weloader.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * Mod Menu 风格双区面板（左可滚动列表 + 搜索框 + 右详情 + 完成按钮）。
 *
 * <p>加载器类跑在 agent/系统类加载器，不能编译继承 MC 类的子类；面板以「反射 + Proxy」实现：
 * 背景/列表/详情由一个实现 {@code eqh}（渲染）+ {@code eqt}（点击/滚轮）+ {@code esn}（旁白）的
 * Proxy 叠加挂件绘制并命中测试；搜索框复用 vanilla {@code epr}；完成按钮复用 vanilla {@code epi}。
 * 所有 MC 类型按 1.20.1 混淆名反射引用。</p>
 *
 * <p>文案全部经 {@link ModMenuI18n} 按当前 locale 解析，缺译回落 en_us；示例模组自身名称/简介属模组数据。</p>
 *
 * <p>映射（javap 核实）：Screen {@code euq}（字段 {@code i:eov} 字体、{@code g:int} 宽、{@code h:int} 高、
 * {@code f:enn} mc 实例）；Renderable {@code eqh}（{@code a(eox,int,int,float)}）；输入监听 {@code eqt}
 * （点击 {@code a(double,double,int)}、滚轮 {@code a(double,double,double,double)}）；GuiGraphics {@code eox}
 * （fill {@code a(int,int,int,int,int)}、左对齐 drawString {@code b(eov,sw,int,int,int)}）；Font {@code eov}
 * （{@code b(String)} 宽）；EditBox {@code epr}（构造 {@code (eov,int,int,int,int,sw)}、应答
 * {@code b(Consumer<String>)}、取值 {@code b()}）；LanguageManager {@code fwb}（locale {@code a()}）；
 * Component {@code sw}（{@code b(String)} 字面量）。</p>
 */
final class ModMenuPanel {

    // 混淆类名/字段/方法名全部由活动版本描述解析，见 VersionProfile；本类不再硬编码混淆字面量。

    // 面板配色（ARGB）
    private static final int COLOR_DIM = 0xB0000000;
    private static final int COLOR_PANEL = 0xFF1E1E1E;
    private static final int COLOR_ROW = 0xFF2E2E2E;
    private static final int COLOR_SELECTED = 0xFF555555;
    private static final int COLOR_SCROLL_TRACK = 0xFF242424;
    private static final int COLOR_SCROLL_THUMB = 0xFF666666;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_SECONDARY = 0xFFB0B0B0;

    private static final int ROW_H = 22;
    private static final int PAD = 12;

    private final Object screen;
    private final List<ModViewEntry> entries;
    /** 当前过滤后的全量索引（指向 {@link #entries}）。 */
    private final List<Integer> filtered = new ArrayList<>();
    private final List<Object> widgets = new ArrayList<>();
    private final List<Object> hiddenVanilla = new ArrayList<>();
    /** 面板打开期间被暂存的原版标题屏标语（SplashRenderer），关闭后原样还原。 */
    private Object hiddenSplash;

    private String searchText = "";
    private int selected = 0;
    private int scrollOffset = 0;
    private boolean open = false;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int listX;
    private int listW;
    private int listTop;
    private int listBottom;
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
     * 打开面板：按当前屏宽高计算布局，叠加背景挂件、搜索框与完成按钮。
     */
    void open() throws ReflectiveOperationException {
        int sw = screenIntField(profile().fld(ObfKeys.FIELD_SCREEN_WIDTH));
        int sh = screenIntField(profile().fld(ObfKeys.FIELD_SCREEN_HEIGHT));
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
        listTop = panelY + 52;
        listBottom = panelY + panelH - 34;

        filter();

        Object background = Proxy.newProxyInstance(
                ModMenuPanel.class.getClassLoader(),
                new Class<?>[]{loadClass(ObfKeys.RENDERABLE), loadClass(ObfKeys.WIDGET_LISTENER),
                        loadClass(ObfKeys.NARRATE)},
                new BackgroundHandler());
        addWidget(background);
        widgets.add(background);

        Object searchBox = buildSearchBox();
        if (searchBox != null) {
            addWidget(searchBox);
            widgets.add(searchBox);
        }

        Object done = buildButton(mid - 60, panelY + panelH - 28, 120, 20,
                i18n("menu.done"), onPressProxy(-1));
        addWidget(done);
        widgets.add(done);

        hideVanillaButtons();
        hideVanillaSplash();
        open = true;
        Log.info("模组面板已打开，条目 " + entries.size() + "，选中 " + selected);
    }

    /** 关闭面板：从 n/k/l 三张表显式移除我方挂件，并还原原生按钮与标语。 */
    void close() {
        open = false;
        restoreVanillaSplash();
        restoreVanillaButtons();
        try {
            for (Object w : widgets) {
                removeWidget(w);
            }
        } catch (Throwable t) {
            Log.error("关闭模组面板失败: " + rootCause(t));
        }
        widgets.clear();
        filtered.clear();
        scrollOffset = 0;
    }

    // ===== 过滤 / 选中 =====

    private void filter() {
        filtered.clear();
        String q = searchText == null ? "" : searchText.trim().toLowerCase();
        for (int i = 0; i < entries.size(); i++) {
            ModViewEntry e = entries.get(i);
            if (q.isEmpty() || matches(e, q)) {
                filtered.add(i);
            }
        }
        if (selected >= entries.size() || !filtered.contains(selected)) {
            selected = filtered.isEmpty() ? -1 : filtered.get(0);
        }
        scrollOffset = clampScroll(scrollOffset);
    }

    private static boolean matches(ModViewEntry e, String q) {
        return contains(e.getName(), q) || contains(e.getVersion(), q) || contains(e.getAuthors(), q);
    }

    private static boolean contains(String text, String q) {
        return text != null && text.toLowerCase().contains(q);
    }

    private void selectFiltered(int filteredIndex) {
        if (filteredIndex < 0 || filteredIndex >= filtered.size()) {
            return;
        }
        selected = filtered.get(filteredIndex);
        ensureVisible(filteredIndex);
        Log.info("选中模组条目: " + entries.get(selected).getName());
    }

    private int visibleRows() {
        return Math.max(1, (listBottom - listTop) / ROW_H);
    }

    private int clampScroll(int offset) {
        int max = Math.max(0, filtered.size() - visibleRows());
        return Math.max(0, Math.min(offset, max));
    }

    private void ensureVisible(int filteredIndex) {
        int first = scrollOffset;
        int last = first + visibleRows() - 1;
        if (filteredIndex < first) {
            scrollOffset = filteredIndex;
        } else if (filteredIndex > last) {
            scrollOffset = filteredIndex - visibleRows() + 1;
        }
        scrollOffset = clampScroll(scrollOffset);
    }

    private void onSearch(String value) {
        searchText = value == null ? "" : value;
        filter();
    }

    // ===== 绘制 Proxy =====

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
                // 滚轮：a(double,double,double,double)；其余四参为渲染 a(eox,int,int,float)。
                if (args[0] instanceof Double) {
                    wheel((Double) args[0], (Double) args[1], (Double) args[2], (Double) args[3]);
                } else {
                    render(args[0]);
                }
                return defaultValue(method.getReturnType());
            }
            // 点击命中：eqt.a(double mouseX, double mouseY, int button)
            if ("a".equals(name) && args != null && args.length == 3) {
                click((int) (double) (Double) args[0], (int) (double) (Double) args[1]);
                return defaultValue(method.getReturnType());
            }
            return defaultValue(method.getReturnType());
        }
    }

    private void click(int mx, int my) {
        if (!open) {
            return;
        }
        for (int j = 0; j < filtered.size(); j++) {
            int ry = listTop + (j - scrollOffset) * ROW_H;
            if (ry < listTop || ry > listBottom - ROW_H) {
                continue;
            }
            if (mx >= listX && mx <= listX + listW && my >= ry && my <= ry + ROW_H - 2) {
                selectFiltered(j);
                return;
            }
        }
    }

    private void wheel(double mx, double my, double scrollX, double scrollY) {
        if (!open) {
            return;
        }
        int delta = scrollY < 0 ? 1 : -1;
        scrollOffset = clampScroll(scrollOffset + delta);
    }

    private void render(Object graphics) {
        if (!open) {
            return;
        }
        try {
            Class<?> euq = loadClass(ObfKeys.SCREEN);
            Object font = readField(euq, screen, profile().fld(ObfKeys.FIELD_SCREEN_FONT));
            Method fill = loadClass(ObfKeys.GUI_GRAPHICS).getDeclaredMethod(
                    profile().mtd(ObfKeys.METHOD_GUI_FILL), int.class, int.class, int.class, int.class, int.class);
            Method draw = loadClass(ObfKeys.GUI_GRAPHICS).getDeclaredMethod(
                    profile().mtd(ObfKeys.METHOD_GUI_DRAW_STRING), loadClass(ObfKeys.FONT),
                    loadClass(ObfKeys.COMPONENT), int.class, int.class, int.class);
            Method literal = loadClass(ObfKeys.COMPONENT).getDeclaredMethod(
                    profile().mtd(ObfKeys.METHOD_COMPONENT_LITERAL), String.class);
            Method width = loadClass(ObfKeys.FONT).getDeclaredMethod(
                    profile().mtd(ObfKeys.METHOD_FONT_WIDTH), String.class);

            int g = screenIntField(profile().fld(ObfKeys.FIELD_SCREEN_WIDTH));
            int h = screenIntField(profile().fld(ObfKeys.FIELD_SCREEN_HEIGHT));
            fill.invoke(graphics, 0, 0, g, h, COLOR_DIM);
            fill.invoke(graphics, panelX, panelY, panelX + panelW, panelY + panelH, COLOR_PANEL);

            draw.invoke(graphics, font, literal.invoke(null, i18n("menu.title", entries.size())),
                    panelX + PAD, panelY + 10, COLOR_TEXT);

            renderList(graphics, font, fill, draw, literal, width);
            renderDetail(graphics, font, fill, draw, literal, width);
        } catch (Throwable t) {
            Log.error("面板渲染失败: " + rootCause(t));
        }
    }

    private void renderList(Object graphics, Object font, Method fill, Method draw,
                            Method literal, Method width) throws ReflectiveOperationException {
        // 搜索框底色槽位
        fill.invoke(graphics, listX, panelY + 28, listX + listW, panelY + 48, COLOR_ROW);

        if (filtered.isEmpty()) {
            String emptyKey = entries.isEmpty() ? "list.empty" : "list.noMatch";
            draw.invoke(graphics, font, literal.invoke(null, i18n(emptyKey)),
                    listX + 6, listTop + 6, COLOR_SECONDARY);
            return;
        }

        int visible = visibleRows();
        for (int j = 0; j < filtered.size(); j++) {
            int row = j - scrollOffset;
            if (row < 0 || row >= visible) {
                continue;
            }
            int ry = listTop + row * ROW_H;
            int entryIndex = filtered.get(j);
            ModViewEntry e = entries.get(entryIndex);
            int color = entryIndex == selected ? COLOR_SELECTED : COLOR_ROW;
            fill.invoke(graphics, listX, ry, listX + listW, ry + ROW_H - 2, color);
            String label = e.getName() + "  v" + e.getVersion();
            draw.invoke(graphics, font, literal.invoke(null, label),
                    listX + 6, ry + 7, COLOR_TEXT);
        }

        renderScrollbar(graphics, fill);
    }

    private void renderScrollbar(Object graphics, Method fill) throws ReflectiveOperationException {
        if (filtered.size() <= visibleRows()) {
            return;
        }
        int barX = listX + listW - 6;
        fill.invoke(graphics, barX, listTop, barX + 6, listBottom, COLOR_SCROLL_TRACK);
        int trackH = listBottom - listTop;
        int thumbH = Math.max(16, trackH * visibleRows() / filtered.size());
        int max = filtered.size() - visibleRows();
        int thumbY = listTop + (max == 0 ? 0 : (trackH - thumbH) * scrollOffset / max);
        fill.invoke(graphics, barX, thumbY, barX + 6, thumbY + thumbH, COLOR_SCROLL_THUMB);
    }

    private void renderDetail(Object graphics, Object font, Method fill, Method draw,
                              Method literal, Method width) throws ReflectiveOperationException {
        if (selected < 0) {
            return;
        }
        ModViewEntry sel = entries.get(selected);
        int dx = detailX;
        int dy = panelY + 34;
        fill.invoke(graphics, dx, dy, dx + 32, dy + 32, COLOR_ROW);
        draw.invoke(graphics, font, literal.invoke(null, sel.getName()), dx + 42, dy + 2, COLOR_TEXT);
        draw.invoke(graphics, font, literal.invoke(null,
                i18n("label.version") + " " + sel.getVersion()), dx + 42, dy + 14, COLOR_SECONDARY);
        draw.invoke(graphics, font, literal.invoke(null,
                i18n("label.author") + " " + sel.getAuthors()), dx, dy + 44, COLOR_SECONDARY);
        draw.invoke(graphics, font, literal.invoke(null,
                i18n("label.source") + " " + sel.getSourceLabel()), dx, dy + 58, COLOR_SECONDARY);

        List<String> descLines = wrap(sel.getDescription(), detailW, font, width);
        int ly = dy + 78;
        int maxY = panelY + panelH - 36;
        for (String line : descLines) {
            if (ly > maxY) {
                break;
            }
            draw.invoke(graphics, font, literal.invoke(null, line), dx, ly, COLOR_SECONDARY);
            ly += 12;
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

    private String i18n(String key, Object... args) {
        return ModMenuI18n.resolve(currentLocale(), key, args);
    }

    /** 从 Screen → mc 实例 → LanguageManager 反射读取当前 locale；失败回落 en_us。 */
    private String currentLocale() {
        try {
            Object mc = readField(loadClass(ObfKeys.SCREEN), screen,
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

    private Object buildSearchBox() throws ReflectiveOperationException {
        Class<?> fontCls = loadClass(ObfKeys.FONT);
        Object font = readField(loadClass(ObfKeys.SCREEN), screen,
                profile().fld(ObfKeys.FIELD_SCREEN_FONT));
        Object placeholder = componentLiteral(ModMenuI18n.resolve(currentLocale(), "search.placeholder"));
        java.lang.reflect.Constructor<?> ctor = loadClass(ObfKeys.EDITBOX).getDeclaredConstructor(
                fontCls, int.class, int.class, int.class, int.class, loadClass(ObfKeys.COMPONENT));
        ctor.setAccessible(true);
        Object box = ctor.newInstance(font, listX, panelY + 28, listW, 20, placeholder);
        // 应答：输入变化即重新过滤
        Method responder = box.getClass().getDeclaredMethod(
                profile().mtd(ObfKeys.METHOD_EDITBOX_RESPONDER), java.util.function.Consumer.class);
        responder.setAccessible(true);
        responder.invoke(box, (java.util.function.Consumer<String>) this::onSearch);
        return box;
    }

    private Object buildButton(int x, int y, int w, int h, String label, Object onPress)
            throws ReflectiveOperationException {
        Class<?> buttonCls = loadClass(ObfKeys.BUTTON);
        Class<?> onPressCls = loadClass(ObfKeys.BUTTON_ON_PRESS);
        Class<?> narrationCls = loadClass(ObfKeys.BUTTON_NARRATION);
        Object narration = defaultNarration(buttonCls);
        Object labelComp = componentLiteral(label);
        java.lang.reflect.Constructor<?> ctor = buttonCls.getDeclaredConstructor(
                int.class, int.class, int.class, int.class,
                loadClass(ObfKeys.COMPONENT), onPressCls, narrationCls);
        ctor.setAccessible(true);
        return ctor.newInstance(x, y, w, h, labelComp, onPress, narration);
    }

    private Object onPressProxy(int index) {
        Class<?> onPressCls;
        try {
            onPressCls = loadClass(ObfKeys.BUTTON_ON_PRESS);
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
                    ModMenuHook.releasePanel(screen);
                    Log.info("完成按钮按下，关闭模组面板");
                }
            }
            return defaultValue(method.getReturnType());
        };
        return Proxy.newProxyInstance(onPressCls.getClassLoader(), new Class<?>[]{onPressCls}, handler);
    }

    private void hideVanillaButtons() throws ReflectiveOperationException {
        Field n = loadClass(ObfKeys.SCREEN).getDeclaredField(profile().fld(ObfKeys.FIELD_SCREEN_RENDERABLES));
        n.setAccessible(true);
        List<?> list = (List<?>) n.get(screen);
        Class<?> buttonCls = loadClass(ObfKeys.BUTTON);
        Field visibleField = loadClass(ObfKeys.ABSTRACT_WIDGET).getDeclaredField(
                profile().fld(ObfKeys.FIELD_WIDGET_VISIBLE));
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
            Field visibleField = loadClass(ObfKeys.ABSTRACT_WIDGET).getDeclaredField(
                    profile().fld(ObfKeys.FIELD_WIDGET_VISIBLE));
            visibleField.setAccessible(true);
            for (Object w : hiddenVanilla) {
                visibleField.setBoolean(w, true);
            }
        } catch (Throwable t) {
            Log.error("恢复原生按钮失败: " + rootCause(t));
        }
        hiddenVanilla.clear();
    }

    /**
     * 隐藏原版标题屏标语（random splash）。
     *
     * <p>映射（client-mappings + javap 核实）：TitleScreen {@code euw} 持有 {@code private eqi m}
     * （SplashRenderer，非 final）；其 {@code render} 对 {@code m} 有 null 判空，置空后该帧起不再绘制，
     * 且标语在 {@code init()} 时由 SplashManager 取一次，不会每帧重建。暂存原对象，关闭时原样还原。</p>
     */
    private void hideVanillaSplash() {
        try {
            Field splashField = screen.getClass().getDeclaredField(profile().fld(ObfKeys.FIELD_SPLASH));
            splashField.setAccessible(true);
            Object current = splashField.get(screen);
            if (current != null) {
                hiddenSplash = current;
                splashField.set(screen, null);
            }
        } catch (Throwable t) {
            Log.error("隐藏标题屏标语失败: " + rootCause(t));
        }
    }

    /** 关闭面板后还原被暂存的原版标语对象；未暂存则不动。 */
    private void restoreVanillaSplash() {
        try {
            if (hiddenSplash != null) {
                Field splashField = screen.getClass().getDeclaredField(profile().fld(ObfKeys.FIELD_SPLASH));
                splashField.setAccessible(true);
                splashField.set(screen, hiddenSplash);
                hiddenSplash = null;
            }
        } catch (Throwable t) {
            Log.error("恢复标题屏标语失败: " + rootCause(t));
        }
    }

    /** 从 n / k / l 三张表按身份移除我方挂件，避免关闭后残留渲染。 */
    private void removeWidget(Object widget) throws ReflectiveOperationException {
        Class<?> screenCls = loadClass(ObfKeys.SCREEN);
        String[] lists = {
                profile().fld(ObfKeys.FIELD_SCREEN_RENDERABLES),
                profile().fld(ObfKeys.FIELD_SCREEN_WIDGETS),
                profile().fld(ObfKeys.FIELD_SCREEN_NARRATABLES)};
        for (String name : lists) {
            Field f = screenCls.getDeclaredField(name);
            f.setAccessible(true);
            List<?> list = (List<?>) f.get(screen);
            list.remove(widget);
        }
    }

    private void addWidget(Object widget) throws ReflectiveOperationException {
        Method m = loadClass(ObfKeys.SCREEN).getDeclaredMethod(
                profile().mtd(ObfKeys.METHOD_SCREEN_ADD_WIDGET), loadClass(ObfKeys.WIDGET_LISTENER));
        m.setAccessible(true);
        m.invoke(screen, widget);
    }

    private Object componentLiteral(String text) throws ReflectiveOperationException {
        return loadClass(ObfKeys.COMPONENT).getDeclaredMethod(
                profile().mtd(ObfKeys.METHOD_COMPONENT_LITERAL), String.class).invoke(null, text);
    }

    private Object readField(Class<?> euq, Object self, String name) throws ReflectiveOperationException {
        Field f = euq.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(self);
    }

    private int screenIntField(String fieldName) {
        try {
            Field f = loadClass(ObfKeys.SCREEN).getDeclaredField(fieldName);
            f.setAccessible(true);
            return f.getInt(screen);
        } catch (Throwable t) {
            return 0;
        }
    }

    private Object defaultNarration(Class<?> buttonCls) throws ReflectiveOperationException {
        Field field = buttonCls.getDeclaredField(profile().fld(ObfKeys.FIELD_BUTTON_DEFAULT_NARRATION));
        field.setAccessible(true);
        return field.get(null);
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
}
