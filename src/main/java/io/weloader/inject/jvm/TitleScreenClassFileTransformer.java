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
 * JVM 层 {@link ClassFileTransformer}：在 MC 标题屏（1.20.1 混淆名 {@code euw}）
 * 初始化方法 {@code b()V} 头部织入一条静态调用，回调到加载器侧 hook。
 *
 * <p>仅在加载期路径生效；未命中的类直通返回原字节，不记录为命中。</p>
 */
public final class TitleScreenClassFileTransformer implements ClassFileTransformer {

    private static final String TARGET_DESC = "()V";
    private static final String HOOK_CLASS = "io/weloader/inject/ui/ModMenuHook";
    private static final String HOOK_METHOD = "onTitleScreenInit";
    private static final String HOOK_DESC = "(Ljava/lang/Object;)V";

    /** @return 活动版本标题屏 init 方法混淆名；描述缺失返回 {@code null}。 */
    private static String targetMethod() {
        return VersionProfiles.active().mtd(ObfKeys.METHOD_SCREEN_INIT);
    }

    private final List<TransformObservation> observations = Collections.synchronizedList(new ArrayList<>());
    private volatile int transformCallCount = 0;

    /**
     * 目标类匹配器（测试与注册路径共用）。目标混淆名由活动版本描述解析；描述缺失时不命中。
     *
     * @param internalName 类 internal name
     * @return 是否为标题屏目标类
     */
    public static boolean matches(String internalName) {
        String target = VersionProfiles.active().cls(ObfKeys.TITLE_SCREEN);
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
        if (target == null) {
            record(className, beforeLength, beforeLength, false);
            Log.warn("标题屏 init 方法描述缺失，直通原字节: " + className);
            return classfileBuffer;
        }
        try {
            ClassReader reader = new ClassReader(classfileBuffer);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            final boolean[] methodFound = {false};
            String targetMethod = target;
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (targetMethod.equals(name) && TARGET_DESC.equals(descriptor)) {
                        methodFound[0] = true;
                        return new HeadHookVisitor(delegate);
                    }
                    return delegate;
                }
            }, 0);

            if (!methodFound[0]) {
                record(className, beforeLength, beforeLength, false);
                Log.warn("目标方法未找到: " + className + "#" + targetMethod + TARGET_DESC);
                return classfileBuffer;
            }

            byte[] transformed = writer.toByteArray();
            record(className, beforeLength, transformed.length, true);
            Log.info("字节码植入命中标题屏: " + className + "（" + beforeLength + " → " + transformed.length + " 字节）");
            return transformed;
        } catch (Throwable t) {
            record(className, beforeLength, beforeLength, false);
            Log.warn("标题屏字节码转换失败，直通原字节: " + t.getMessage());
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
     * 方法访问者：在目标方法体 HEAD 织入 {@code aload_0; invokestatic hook}。
     */
    private static final class HeadHookVisitor extends MethodVisitor {

        private HeadHookVisitor(MethodVisitor delegate) {
            super(Opcodes.ASM9, delegate);
        }

        @Override
        public void visitCode() {
            super.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_CLASS, HOOK_METHOD, HOOK_DESC, false);
        }
    }
}
