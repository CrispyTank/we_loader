package io.weloader.inject.ui;

import io.weloader.inject.profile.ObfKeys;
import io.weloader.inject.profile.VersionProfile;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.util.Log;

import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 启动加载屏（{@code eud} / LoadingOverlay）右下角图标 hook。
 *
 * <p>所有 MC 类型按 1.20.1 混淆名反射引用，不直接 implements MC 类；反射失败一律隔离记录，
 * 不抛到 MC 渲染主线程。图标纹理在首次渲染时从加载器自身 jar 内读取，经
 * {@code NativeImage} → {@code DynamicTexture} 上传并注册进 {@code TextureManager}，
 * 随后在加载屏渲染尾部以右下角 32px 透明贴图叠加。</p>
 *
 * <p>边界：本 hook 只挂在 {@code eud} 上；资源重载进度屏 {@code euo}（ProgressScreen）、
 * 模组菜单面板（{@code ModMenuPanel}）与标题屏 {@code euw} 均不绘制该图标。</p>
 */
public final class LoadingIconHook {

    /** 实际上传 GL 的小尺寸贴图（32×32 RGBA），与屏幕绘制尺寸 1:1。 */
    private static final String ICON_RESOURCE = "/assets/weloader/textures/icon-32.png";
    private static final String TEXTURE_NAMESPACE = "weloader";
    private static final String TEXTURE_PATH = "icon";

    private static final int ICON_SIZE = 32;
    private static final int MARGIN = 10;

    private static volatile Object resourceLocation;
    private static volatile boolean textureReady = false;
    private static volatile boolean textureFailed = false;

    private LoadingIconHook() {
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
     * 启动加载屏渲染尾部回调（由字节码转换器织入）。
     *
     * @param overlay  加载屏实例（Object 形态，避免直接引用 MC 类型）
     * @param graphics  GuiGraphics 实例
     * @param mouseX   鼠标 X（原版渲染参数，hook 不使用）
     * @param mouseY   鼠标 Y（原版渲染参数，hook 不使用）
     * @param partialTick 部分帧时间（hook 不使用）
     */
    public static void onRender(Object overlay, Object graphics, int mouseX, int mouseY, float partialTick) {
        if (overlay == null || graphics == null) {
            return;
        }
        try {
            if (!textureReady && !textureFailed) {
                resourceLocation = registerTexture(overlay);
                textureReady = resourceLocation != null;
                textureFailed = !textureReady;
                if (textureFailed) {
                    Log.error("加载屏图标纹理注册失败，本帧起跳过图标绘制");
                    return;
                }
                Log.info("加载屏图标纹理已注册");
            }
            if (!textureReady) {
                return;
            }
            drawIcon(graphics);
        } catch (Throwable t) {
            Log.error("加载屏图标绘制失败: " + rootCause(t));
        }
    }

    /** 从加载器 jar 读取 PNG，解码为 DynamicTexture 并注册进 TextureManager。 */
    private static Object registerTexture(Object overlay) throws ReflectiveOperationException {
        InputStream png = LoadingIconHook.class.getResourceAsStream(ICON_RESOURCE);
        if (png == null) {
            Log.error("加载器 jar 内未找到图标资源: " + ICON_RESOURCE);
            return null;
        }
        Object nativeImage = readNativeImage(png);
        if (nativeImage == null) {
            return null;
        }
        Constructor<?> dynamicCtor = loadClass(ObfKeys.DYNAMIC_TEXTURE)
                .getDeclaredConstructor(loadClass(ObfKeys.NATIVE_IMAGE));
        dynamicCtor.setAccessible(true);
        Object texture = dynamicCtor.newInstance(nativeImage);

        Object minecraft = readMinecraft(overlay);
        if (minecraft == null) {
            return null;
        }
        Object textureManager = readTextureManager(minecraft);
        if (textureManager == null) {
            return null;
        }

        Constructor<?> locCtor = loadClass(ObfKeys.RESOURCE_LOCATION)
                .getDeclaredConstructor(String.class, String.class);
        locCtor.setAccessible(true);
        Object loc = locCtor.newInstance(TEXTURE_NAMESPACE, TEXTURE_PATH);

        Method register = loadClass(ObfKeys.TEXTURE_MANAGER)
                .getDeclaredMethod(profile().mtd(ObfKeys.METHOD_TEXTURE_REGISTER),
                        loadClass(ObfKeys.RESOURCE_LOCATION), loadClass(ObfKeys.ABSTRACT_TEXTURE));
        register.setAccessible(true);
        register.invoke(textureManager, loc, texture);
        return loc;
    }

    private static Object readNativeImage(InputStream png) {
        try (InputStream in = png) {
            Method read = loadClass(ObfKeys.NATIVE_IMAGE).getDeclaredMethod(
                    profile().mtd(ObfKeys.METHOD_NATIVE_IMAGE_READ), InputStream.class);
            read.setAccessible(true);
            return read.invoke(null, in);
        } catch (Throwable t) {
            Log.error("NativeImage 解码图标失败: " + rootCause(t));
            return null;
        }
    }

    private static Object readMinecraft(Object overlay) throws ReflectiveOperationException {
        Field minecraftField = overlay.getClass().getDeclaredField(
                profile().fld(ObfKeys.FIELD_OVERLAY_MC));
        minecraftField.setAccessible(true);
        return minecraftField.get(overlay);
    }

    private static Object readTextureManager(Object minecraft) throws ReflectiveOperationException {
        // 公开取值器优先；私有字段兜底。
        try {
            Method getter = minecraft.getClass().getMethod(
                    profile().mtd(ObfKeys.METHOD_MC_TEXTURE_MANAGER));
            getter.setAccessible(true);
            return getter.invoke(minecraft);
        } catch (Throwable ignored) {
            Field managerField = minecraft.getClass().getDeclaredField(
                    profile().fld(ObfKeys.FIELD_MC_TEXTURE_MANAGER));
            managerField.setAccessible(true);
            return managerField.get(minecraft);
        }
    }

    private static void drawIcon(Object graphics) throws ReflectiveOperationException {
        int screenWidth = screenDimension(graphics, profile().mtd(ObfKeys.METHOD_GUI_WIDTH));
        int screenHeight = screenDimension(graphics, profile().mtd(ObfKeys.METHOD_GUI_HEIGHT));
        int x = screenWidth - MARGIN - ICON_SIZE;
        int y = screenHeight - MARGIN - ICON_SIZE;

        Class<?> graphicsCls = loadClass(ObfKeys.GUI_GRAPHICS);
        Class<?> locCls = loadClass(ObfKeys.RESOURCE_LOCATION);
        // 最深层 innerBlit：(ResourceLocation, int left, int right, int top, int bottom, int z,
        // float u0, float u1, float v0, float v1)。UV 取整张贴图 0..1，目标矩形即屏幕尺寸，
        // 不依赖上层 blit 重载对贴图尺寸的 256 假设，避免重载选错导致裁切/空白。
        Method innerBlit = graphicsCls.getDeclaredMethod(profile().mtd(ObfKeys.METHOD_GUI_INNER_BLIT),
                locCls, int.class, int.class,
                int.class, int.class, int.class, float.class, float.class, float.class, float.class);
        innerBlit.setAccessible(true);
        innerBlit.invoke(graphics, resourceLocation, x, x + ICON_SIZE, y, y + ICON_SIZE, 0,
                0F, 1F, 0F, 1F);
    }

    private static int screenDimension(Object graphics, String method) throws ReflectiveOperationException {
        Method m = loadClass(ObfKeys.GUI_GRAPHICS).getDeclaredMethod(method);
        m.setAccessible(true);
        return (int) m.invoke(graphics);
    }

    private static String rootCause(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null) {
            c = c.getCause();
        }
        return c.getClass().getName() + ": " + c.getMessage();
    }
}
