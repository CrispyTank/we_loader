package io.weloader.inject.profile;

/**
 * 版本描述层使用的语义键常量。
 *
 * <p>同一逻辑目标在不同游戏版本下的混淆名不同，hook / transformer 只引用这里的语义键，
 * 具体混淆名由 {@link VersionProfile} 按版本解析。禁止在注入代码里再硬编码混淆字面量。</p>
 */
public final class ObfKeys {

    private ObfKeys() {
    }

    // ===== 类（binary/内部混淆名） =====
    /** Screen 基类（1.20.1: euq）。 */
    public static final String SCREEN = "screen";
    /** 可渲染挂件接口（1.20.1: eqh）。 */
    public static final String RENDERABLE = "renderable";
    /** 挂件输入监听接口（1.20.1: eqt）。 */
    public static final String WIDGET_LISTENER = "widgetListener";
    /** 可旁白接口（1.20.1: esn）。 */
    public static final String NARRATE = "narratable";
    /** GuiGraphics（1.20.1: eox）。 */
    public static final String GUI_GRAPHICS = "guiGraphics";
    /** Font（1.20.1: eov）。 */
    public static final String FONT = "font";
    /** Button（1.20.1: epi）。 */
    public static final String BUTTON = "button";
    /** Button.OnPress 内部接口（1.20.1: epi$c）。 */
    public static final String BUTTON_ON_PRESS = "buttonOnPress";
    /** Button 旁白内部接口（1.20.1: epi$b）。 */
    public static final String BUTTON_NARRATION = "buttonNarration";
    /** 抽象挂件基类（1.20.1: epf）。 */
    public static final String ABSTRACT_WIDGET = "abstractWidget";
    /** Component（1.20.1: sw）。 */
    public static final String COMPONENT = "component";
    /** Minecraft 实例（1.20.1: enn）。 */
    public static final String MINECRAFT = "minecraft";
    /** LanguageManager（1.20.1: fwb）。 */
    public static final String LANGUAGE_MANAGER = "languageManager";
    /** EditBox（1.20.1: epr）。 */
    public static final String EDITBOX = "editBox";
    /** TextureManager（1.20.1: fuw）。 */
    public static final String TEXTURE_MANAGER = "textureManager";
    /** DynamicTexture（1.20.1: fui）。 */
    public static final String DYNAMIC_TEXTURE = "dynamicTexture";
    /** AbstractTexture（1.20.1: fug）。 */
    public static final String ABSTRACT_TEXTURE = "abstractTexture";
    /** NativeImage（1.20.1: ehk）。 */
    public static final String NATIVE_IMAGE = "nativeImage";
    /** ResourceLocation（1.20.1: acq）。 */
    public static final String RESOURCE_LOCATION = "resourceLocation";

    /** 标题屏（1.20.1: euw）。 */
    public static final String TITLE_SCREEN = "titleScreen";
    /** 启动加载屏 LoadingOverlay（1.20.1: eud）。 */
    public static final String LOADING_OVERLAY = "loadingOverlay";
    /** 资源重载进度屏 ProgressScreen（1.20.1: euo，排除项）。 */
    public static final String PROGRESS_SCREEN = "progressScreen";

    // ===== 字段（混淆名） =====
    /** Screen → Minecraft 实例字段（1.20.1: f）。 */
    public static final String FIELD_SCREEN_MC = "fieldScreenMc";
    /** Screen 渲染表字段（1.20.1: n）。 */
    public static final String FIELD_SCREEN_RENDERABLES = "fieldScreenRenderables";
    /** Screen 挂件表字段（1.20.1: k）。 */
    public static final String FIELD_SCREEN_WIDGETS = "fieldScreenWidgets";
    /** Screen 旁白表字段（1.20.1: l）。 */
    public static final String FIELD_SCREEN_NARRATABLES = "fieldScreenNarratables";
    /** Screen 字体字段（1.20.1: i）。 */
    public static final String FIELD_SCREEN_FONT = "fieldScreenFont";
    /** Screen 宽字段（1.20.1: g）。 */
    public static final String FIELD_SCREEN_WIDTH = "fieldScreenWidth";
    /** Screen 高字段（1.20.1: h）。 */
    public static final String FIELD_SCREEN_HEIGHT = "fieldScreenHeight";
    /** Minecraft → LanguageManager 字段（1.20.1: am）。 */
    public static final String FIELD_MC_LANGUAGE = "fieldMcLanguage";
    /** 挂件可见性字段（1.20.1: s）。 */
    public static final String FIELD_WIDGET_VISIBLE = "fieldWidgetVisible";
    /** Button 静态默认旁白字段（1.20.1: x）。 */
    public static final String FIELD_BUTTON_DEFAULT_NARRATION = "fieldButtonDefaultNarration";
    /** 标题屏 SplashRenderer 字段（1.20.1: m）。 */
    public static final String FIELD_SPLASH = "fieldSplash";
    /** 启动加载屏 → Minecraft 实例字段（1.20.1: m）。 */
    public static final String FIELD_OVERLAY_MC = "fieldOverlayMc";
    /** Minecraft 私有 TextureManager 字段（1.20.1: N，兜底）。 */
    public static final String FIELD_MC_TEXTURE_MANAGER = "fieldMcTextureManager";

    // ===== 方法（混淆名） =====
    /** Screen.addRenderableWidget（1.20.1: d）。 */
    public static final String METHOD_SCREEN_ADD_WIDGET = "methodScreenAddWidget";
    /** LanguageManager.localeCode（1.20.1: a）。 */
    public static final String METHOD_LANG_LOCALE = "methodLangLocale";
    /** Component.literal 静态方法（1.20.1: b）。 */
    public static final String METHOD_COMPONENT_LITERAL = "methodComponentLiteral";
    /** Font.width（1.20.1: b）。 */
    public static final String METHOD_FONT_WIDTH = "methodFontWidth";
    /** GuiGraphics.fill（1.20.1: a）。 */
    public static final String METHOD_GUI_FILL = "methodGuiFill";
    /** GuiGraphics.drawString 左对齐（1.20.1: b）。 */
    public static final String METHOD_GUI_DRAW_STRING = "methodGuiDrawString";
    /** Minecraft 取 TextureManager 的公开取值器（1.20.1: X）。 */
    public static final String METHOD_MC_TEXTURE_MANAGER = "methodMcTextureManager";
    /** NativeImage.read 静态方法（1.20.1: a）。 */
    public static final String METHOD_NATIVE_IMAGE_READ = "methodNativeImageRead";
    /** TextureManager.register（1.20.1: a）。 */
    public static final String METHOD_TEXTURE_REGISTER = "methodTextureRegister";
    /** GuiGraphics innerBlit（1.20.1: a，最深层重载）。 */
    public static final String METHOD_GUI_INNER_BLIT = "methodGuiInnerBlit";
    /** GuiGraphics 宽取值（1.20.1: a）。 */
    public static final String METHOD_GUI_WIDTH = "methodGuiWidth";
    /** GuiGraphics 高取值（1.20.1: b）。 */
    public static final String METHOD_GUI_HEIGHT = "methodGuiHeight";
    /** EditBox 应答注册（1.20.1: b）。 */
    public static final String METHOD_EDITBOX_RESPONDER = "methodEditBoxResponder";

    /** 标题屏 init() 方法（1.20.1: b），transformer 织入点。 */
    public static final String METHOD_SCREEN_INIT = "methodScreenInit";
    /** 启动加载屏 render(GuiGraphics,int,int,float) 方法（1.20.1: a），transformer 尾部织入点。 */
    public static final String METHOD_OVERLAY_RENDER = "methodOverlayRender";
}
