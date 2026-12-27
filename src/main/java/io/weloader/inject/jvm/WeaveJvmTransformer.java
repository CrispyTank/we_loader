package io.weloader.inject.jvm;

import io.weloader.inject.profile.ObfKeys;
import io.weloader.inject.profile.VersionProfile;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.inject.ui.LoadingIconHook;
import io.weloader.inject.ui.ModMenuHook;
import io.weloader.util.Log;
import weave.core.WeaveFramework;
import weave.intercept.HookKind;
import weave.intercept.InterceptionInvocation;
import weave.intercept.InterceptionOutcome;
import weave.registration.MixinPhase;
import weave.registration.TargetMatcher;
import weave.validity.ValidityResult;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * JVM 层 {@link ClassFileTransformer}：由一个内部 {@link WeaveFramework} 管线驱动，
 * 取代早先两条手写 ASM 访客。

 * <p>绑定按活动版本描述层解析混淆名：
 * <ul>
 *   <li>标题屏（{@link ObfKeys#TITLE_SCREEN}）init 方法（{@link ObfKeys#METHOD_SCREEN_INIT}，
 *       {@code ()V}）HEAD 回调到 {@link ModMenuHook#onTitleScreenInit(Object)}；</li>
 *   <li>启动加载屏（{@link ObfKeys#LOADING_OVERLAY}）render 方法（{@link ObfKeys#METHOD_OVERLAY_RENDER}，
 *       {@code (L<guiGraphics>;IIF)V}）RETURN 回调到 {@link LoadingIconHook#onRender(Object, Object, int, int, float)}。</li>
 * </ul>
 *
 * <p>未命中的类直通返回 {@code null}，不记为命中；管线转换后再过有效性门禁，门禁失败或任意
 * 异常一律回落原字节，不在 MC 主线程抛错。观察者计数/留痕仅供测试与排障。</p>
 */
public final class WeaveJvmTransformer implements ClassFileTransformer {

    private final WeaveFramework framework = new WeaveFramework();
    private final List<TransformObservation> observations = Collections.synchronizedList(new ArrayList<>());
    private volatile int transformCallCount = 0;
    private volatile int gateFailures = 0;

    public WeaveJvmTransformer() {
        registerBindings();
    }

    /**
     * 按活动版本描述注册两条真实 MC 钩子绑定；描述缺失的一侧静默不挂。
     */
    private void registerBindings() {
        VersionProfile profile = VersionProfiles.active();
        String titleCls = profile.cls(ObfKeys.TITLE_SCREEN);
        String titleMethod = profile.mtd(ObfKeys.METHOD_SCREEN_INIT);
        String overlayCls = profile.cls(ObfKeys.LOADING_OVERLAY);
        String overlayMethod = profile.mtd(ObfKeys.METHOD_OVERLAY_RENDER);
        String gui = profile.cls(ObfKeys.GUI_GRAPHICS);
        String overlayDesc = gui == null ? null : "(L" + gui + ";IIF)V";

        if (titleCls != null && titleMethod != null) {
            TargetMatcher titleMatcher = target -> titleCls.equals(target.internalName());
            framework.registerInterceptor("jvm-title-screen-head", titleMatcher,
                    MixinPhase.BEFORE_TARGET, 0, titleMethod, "()V", HookKind.HEAD,
                    this::onTitleHead);
        }
        if (overlayCls != null && overlayMethod != null && overlayDesc != null) {
            TargetMatcher overlayMatcher = target -> overlayCls.equals(target.internalName());
            framework.registerInterceptor("jvm-overlay-render-return", overlayMatcher,
                    MixinPhase.BEFORE_TARGET, 1, overlayMethod, overlayDesc, HookKind.RETURN_MODIFY,
                    this::onOverlayReturn);
        }
    }

    /** HEAD 回调：把标题屏实例交给 ModMenu 入口挂载。 */
    private InterceptionOutcome onTitleHead(InterceptionInvocation invocation) {
        ModMenuHook.onTitleScreenInit(invocation.receiver());
        return InterceptionOutcome.passThrough();
    }

    /** RETURN 回调：把加载屏实例、GuiGraphics 与渲染参数交给图标 hook。 */
    private InterceptionOutcome onOverlayReturn(InterceptionInvocation invocation) {
        Object graphics = invocation.argument(0);
        int mouseX = invocation.argument(1) == null ? 0 : (Integer) invocation.argument(1);
        int mouseY = invocation.argument(2) == null ? 0 : (Integer) invocation.argument(2);
        float partialTick = invocation.argument(3) == null ? 0F : (Float) invocation.argument(3);
        LoadingIconHook.onRender(invocation.receiver(), graphics, mouseX, mouseY, partialTick);
        return InterceptionOutcome.passThrough();
    }

    /**
     * 标题屏目标类匹配器（描述缺失时不命中）。
     *
     * @param internalName 类 internal name
     * @return 是否为标题屏目标类
     */
    public static boolean matchesTitle(String internalName) {
        String target = VersionProfiles.active().cls(ObfKeys.TITLE_SCREEN);
        return target != null && target.equals(internalName);
    }

    /**
     * 加载屏目标类匹配器（描述缺失时不命中）。
     *
     * @param internalName 类 internal name
     * @return 是否为启动加载屏目标类
     */
    public static boolean matchesOverlay(String internalName) {
        String target = VersionProfiles.active().cls(ObfKeys.LOADING_OVERLAY);
        return target != null && target.equals(internalName);
    }

    private static boolean matchesAny(String internalName) {
        return matchesTitle(internalName) || matchesOverlay(internalName);
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer) {
        transformCallCount++;
        if (className == null || classfileBuffer == null || !matchesAny(className)) {
            return null;
        }
        int beforeLength = classfileBuffer.length;
        byte[] transformed;
        try {
            transformed = framework.pipeline().apply(className, classfileBuffer, loader);
            ValidityResult gate = framework.validityGate().validate(transformed);
            if (!gate.passed()) {
                gateFailures++;
                Log.warn("weave 门禁未通过，直通原字节: " + className + " " + gate.reasons());
                record(className, beforeLength, beforeLength, false);
                return classfileBuffer;
            }
        } catch (Throwable t) {
            Log.warn("weave JVM 转换失败，直通原字节: " + className + ": " + t.getMessage());
            record(className, beforeLength, beforeLength, false);
            return classfileBuffer;
        }
        boolean modified = !Arrays.equals(transformed, classfileBuffer);
        record(className, beforeLength, transformed.length, modified);
        return transformed;
    }

    /**
     * @return 本次 transformer 被调用的总次数（含未命中类）
     */
    public int getTransformCallCount() {
        return transformCallCount;
    }

    /**
     * @return 门禁校验失败次数（回落原字节）
     */
    public int getGateFailureCount() {
        return gateFailures;
    }

    /**
     * @return 命中目标类的转换留痕记录（拷贝）
     */
    public List<TransformObservation> getObservations() {
        synchronized (observations) {
            return new ArrayList<>(observations);
        }
    }

    /**
     * @return 命中目标的转换记录数
     */
    public int getHitCount() {
        return observations.size();
    }

    /**
     * @return 已注册绑定总数（探针用）
     */
    public int getBindingCount() {
        return framework.registrationCount();
    }

    private void record(String internalName, int beforeLength, int afterLength, boolean modified) {
        observations.add(new TransformObservation(internalName, beforeLength, afterLength,
                modified, System.currentTimeMillis()));
    }
}
