package io.weloader.inject.jvm;

import io.weloader.inject.profile.ObfKeys;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.util.Log;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * JVM 层 {@link ClassFileTransformer}：在 MC 启动加载屏（1.20.1 混淆名 {@code eud}，
 * {@code net.minecraft.client.gui.screens.LoadingOverlay}）的渲染方法尾部织入一条静态调用，
 * 回调到加载器侧图标 hook。
 *
 * <p>注意与资源重载进度屏区分：{@code euo}（ProgressScreen）不在本转换器匹配范围内。
 * 未命中的类直通返回原字节，不记录为命中。</p>
 */
public final class LoadingOverlayClassFileTransformer implements ClassFileTransformer {

    private static final String HOOK_CLASS = "io/weloader/inject/ui/LoadingIconHook";
    private static final String HOOK_METHOD = "onRender";
    private static final String HOOK_DESC = "(Ljava/lang/Object;Ljava/lang/Object;IIF)V";

    /** @return 活动版本加载屏 render 方法混淆名；描述缺失返回 {@code null}。 */
    private static String targetMethod() {
        return VersionProfiles.active().mtd(ObfKeys.METHOD_OVERLAY_RENDER);
    }

    /** @return 活动版本 render 描述符，GuiGraphics 形参按版本混淆名拼接。 */
    private static String targetDesc() {
        String gg = VersionProfiles.active().cls(ObfKeys.GUI_GRAPHICS);
        if (gg == null) {
            return null;
        }
        return "(L" + gg + ";IIF)V";
    }

    private final List<TransformObservation> observations = Collections.synchronizedList(new ArrayList<>());
    private volatile int transformCallCount = 0;

    /**
     * 目标类匹配器（测试与注册路径共用）。目标混淆名由活动版本描述解析；描述缺失时不命中。
     *
     * @param internalName 类 internal name
     * @return 是否为启动加载屏目标类
     */
    public static boolean matches(String internalName) {
        String target = VersionProfiles.active().cls(ObfKeys.LOADING_OVERLAY);
        return target != null && target.equals(internalName);
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer) {
        transformCallCount++;
        if (className == null || classfileBuffer == null || !matches(className)) {
            return null;
        }
        return transformOne(className, classfileBuffer);
    }

    private byte[] transformOne(String className, byte[] classfileBuffer) {
        int beforeLength = classfileBuffer.length;
        String target = targetMethod();
        String targetDesc = targetDesc();
        if (target == null || targetDesc == null) {
            record(className, beforeLength, beforeLength, false);
            Log.warn("加载屏 render 方法/描述缺失，直通原字节: " + className);
            return classfileBuffer;
        }
        try {
            ClassReader reader = new ClassReader(classfileBuffer);
            // 尾部织入位于原方法多条分支的 return 前，必须由 ASM 重算栈帧（COMPUTE_FRAMES），
            // 否则原方法栈表缺失新指令帧，JVM 校验会报 "Bad local variable type"。
            // 公共父类查询不加载 MC 类，未知类型统一回落 Object。
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES) {
                @Override
                protected String getCommonSuperClass(String type1, String type2) {
                    return "java/lang/Object";
                }
            };
            final boolean[] methodFound = {false};
            String targetMethod = target;
            String targetDesc2 = targetDesc;
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (targetMethod.equals(name) && targetDesc2.equals(descriptor)) {
                        methodFound[0] = true;
                        return new TailHookVisitor(delegate);
                    }
                    return delegate;
                }
            }, 0);

            if (!methodFound[0]) {
                record(className, beforeLength, beforeLength, false);
                Log.warn("启动加载屏目标方法未找到: " + className + "#" + targetMethod + targetDesc2);
                return classfileBuffer;
            }

            byte[] transformed = writer.toByteArray();
            record(className, beforeLength, transformed.length, true);
            Log.info("字节码植入命中启动加载屏: " + className + "（" + beforeLength + " → " + transformed.length + " 字节）");
            return transformed;
        } catch (Throwable t) {
            record(className, beforeLength, beforeLength, false);
            Log.warn("启动加载屏字节码转换失败，直通原字节: " + t.getMessage());
            return classfileBuffer;
        }
    }

    /**
     * @return 本次 transformer 被调用的总次数（含未命中类）
     */
    public int getTransformCallCount() {
        return transformCallCount;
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

    private void record(String internalName, int beforeLength, int afterLength, boolean modified) {
        observations.add(new TransformObservation(internalName, beforeLength, afterLength,
                modified, System.currentTimeMillis()));
    }

    /**
     * 方法访问者：在每个 {@code return} 指令之前织入静态调用，使图标在原版加载屏内容绘制
     * 完成后再叠加，避免被背景填充/Logo 覆盖。
     */
    private static final class TailHookVisitor extends MethodVisitor {

        private TailHookVisitor(MethodVisitor delegate) {
            super(Opcodes.ASM9, delegate);
        }

        @Override
        public void visitInsn(int opcode) {
            if (opcode == Opcodes.RETURN) {
                insertHook();
            }
            super.visitInsn(opcode);
        }

        private void insertHook() {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitVarInsn(Opcodes.ILOAD, 2);
            mv.visitVarInsn(Opcodes.ILOAD, 3);
            mv.visitVarInsn(Opcodes.FLOAD, 4);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_CLASS, HOOK_METHOD, HOOK_DESC, false);
        }
    }
}
