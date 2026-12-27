package io.weloader.inject.profile;

import io.weloader.util.Log;

import java.util.Map;

/**
 * 版本描述注册表 + 活动 profile 持有位。
 *
 * <p>运行时按 {@code gameVersion} 解析对应的 {@link VersionProfile}；识别不到映射的版本返回
 * {@link VersionProfile#unsupported(String)}，调用方走 no-op 降级，禁止抛异常、禁止凭记忆猜混淆名。</p>
 *
 * <p>当前仅收录经 1.20.1 实测复核的基线描述；其余版本待逐版下载官方 mappings 核对后补充对应 profile。</p>
 */
public final class VersionProfiles {

    private static volatile VersionProfile active;

    private VersionProfiles() {
    }

    /**
     * 按游戏版本解析描述。纯函数，不改动活动位。
     *
     * @param gameVersion 游戏版本字符串（如 {@code 1.20.1}）
     * @return 对应 profile；未知版本返回 unsupported 空描述
     */
    public static VersionProfile forVersion(String gameVersion) {
        if (gameVersion == null || gameVersion.isBlank()) {
            return VersionProfile.unsupported("unknown");
        }
        String v = gameVersion.trim();
        if ("1.20.1".equals(v)) {
            return baseline1201();
        }
        // 兼容簇占位：后续 1.20.2–1.20.6 / 1.21.x 核对 mappings 后在此挂接，
        // 未核对前一律返回 unsupported，不沿用 1.20.1 描述硬套。
        return VersionProfile.unsupported(v);
    }

    /**
     * 以指定版本激活描述层；启动期由 bootstrap 调用。
     *
     * @param gameVersion 游戏版本
     */
    public static void activate(String gameVersion) {
        VersionProfile profile = forVersion(gameVersion);
        active = profile;
        if (!profile.supported()) {
            Log.warn("未收录游戏版本的映射描述（" + profile.gameVersion()
                    + "），注入挂件将静默降级；不猜测混淆名。");
        } else {
            Log.info("版本描述已激活: " + profile.gameVersion());
        }
    }

    /** @return 当前活动 profile；未激活时回落 1.20.1 基线（保持既有测试/行为兼容）。 */
    public static VersionProfile active() {
        VersionProfile p = active;
        return p != null ? p : baseline1201();
    }

    /** @return 1.20.1 基线描述（实测复核）。 */
    public static VersionProfile baseline1201() {
        VersionProfile.Builder b = VersionProfile.builder("1.20.1");

        // 类
        b.cls(ObfKeys.SCREEN, "euq");
        b.cls(ObfKeys.RENDERABLE, "eqh");
        b.cls(ObfKeys.WIDGET_LISTENER, "eqt");
        b.cls(ObfKeys.NARRATE, "esn");
        b.cls(ObfKeys.GUI_GRAPHICS, "eox");
        b.cls(ObfKeys.FONT, "eov");
        b.cls(ObfKeys.BUTTON, "epi");
        b.cls(ObfKeys.BUTTON_ON_PRESS, "epi$c");
        b.cls(ObfKeys.BUTTON_NARRATION, "epi$b");
        b.cls(ObfKeys.ABSTRACT_WIDGET, "epf");
        b.cls(ObfKeys.COMPONENT, "sw");
        b.cls(ObfKeys.MINECRAFT, "enn");
        b.cls(ObfKeys.LANGUAGE_MANAGER, "am");
        b.cls(ObfKeys.EDITBOX, "epr");
        b.cls(ObfKeys.TEXTURE_MANAGER, "fuw");
        b.cls(ObfKeys.DYNAMIC_TEXTURE, "fui");
        b.cls(ObfKeys.ABSTRACT_TEXTURE, "fug");
        b.cls(ObfKeys.NATIVE_IMAGE, "ehk");
        b.cls(ObfKeys.RESOURCE_LOCATION, "acq");
        b.cls(ObfKeys.TITLE_SCREEN, "euw");
        b.cls(ObfKeys.LOADING_OVERLAY, "eud");
        b.cls(ObfKeys.PROGRESS_SCREEN, "euo");

        // 字段
        b.fld(ObfKeys.FIELD_SCREEN_MC, "f");
        b.fld(ObfKeys.FIELD_SCREEN_RENDERABLES, "n");
        b.fld(ObfKeys.FIELD_SCREEN_WIDGETS, "k");
        b.fld(ObfKeys.FIELD_SCREEN_NARRATABLES, "l");
        b.fld(ObfKeys.FIELD_SCREEN_WIDTH, "g");
        b.fld(ObfKeys.FIELD_SCREEN_HEIGHT, "h");
        b.fld(ObfKeys.FIELD_SCREEN_FONT, "i");
        b.fld(ObfKeys.FIELD_MC_LANGUAGE, "am");
        b.fld(ObfKeys.FIELD_WIDGET_VISIBLE, "s");
        b.fld(ObfKeys.FIELD_BUTTON_DEFAULT_NARRATION, "x");
        b.fld(ObfKeys.FIELD_SPLASH, "m");
        b.fld(ObfKeys.FIELD_OVERLAY_MC, "m");
        b.fld(ObfKeys.FIELD_MC_TEXTURE_MANAGER, "N");

        // 方法
        b.mtd(ObfKeys.METHOD_SCREEN_ADD_WIDGET, "d");
        b.mtd(ObfKeys.METHOD_LANG_LOCALE, "a");
        b.mtd(ObfKeys.METHOD_COMPONENT_LITERAL, "b");
        b.mtd(ObfKeys.METHOD_FONT_WIDTH, "b");
        b.mtd(ObfKeys.METHOD_GUI_FILL, "a");
        b.mtd(ObfKeys.METHOD_GUI_DRAW_STRING, "b");
        b.mtd(ObfKeys.METHOD_MC_TEXTURE_MANAGER, "X");
        b.mtd(ObfKeys.METHOD_NATIVE_IMAGE_READ, "a");
        b.mtd(ObfKeys.METHOD_TEXTURE_REGISTER, "a");
        b.mtd(ObfKeys.METHOD_GUI_INNER_BLIT, "a");
        b.mtd(ObfKeys.METHOD_GUI_WIDTH, "a");
        b.mtd(ObfKeys.METHOD_GUI_HEIGHT, "b");
        b.mtd(ObfKeys.METHOD_EDITBOX_RESPONDER, "b");

        return b.build();
    }

    /** 测试隔离用：清空活动位。 */
    static void resetActive() {
        active = null;
    }

    /** 仅供测试：批量查看已收录版本（占位）。 */
    static Map<String, String> supportedVersions() {
        return Map.of("1.20.1", "verified");
    }
}
