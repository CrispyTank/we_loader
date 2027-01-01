package io.weloader.test;

import io.weloader.classloader.ModClassLoader;
import io.weloader.classloader.SharedModClasspath;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import weave.validity.AsmValidityGate;
import weave.validity.ValidityResult;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * beta.8 类加载可见性离线校验：Fabric 聚合共享类路径（跨模组可见）、per-mod 自有优先委派、
 * 父链 / intermediary 翻译回落不回归、门禁 throwaway 父链绑定所属加载器后自有接口可见。
 *
 * <p>红线：全部夹具为合成临时目录 + 合成字节码，虚构包名；不读取真实 MC 映射 blob、真实 mod jar
 * 或 evidence 目录。真实 MC 对象、渲染通道、世界实体机制、Create 外部运行时、Kotlin 协程兼容性
 * 仍为 BLOCKED-on-real-MC，不在本 harness 冒充已验。</p>
 */
public final class SharedClasspathChecks {

    private SharedClasspathChecks() {
    }

    public static void run() throws Exception {
        checkOwnFirstDelegation();
        checkCrossModVisibility();
        checkIntermediaryFallbackStillParentChain();
        checkGateOwnInterfaceVisibility();
    }

    // ---------- 1. 自有优先：同一二进制名，自有加载器先定义，不落到共享 ----------

    private static void checkOwnFirstDelegation() throws Exception {
        Path tmp = Files.createTempDirectory("shared-classpath-own");
        try {
            Path dirA = tmp.resolve("a");
            Files.createDirectories(dirA);
            String ownA = "com/weloader/synth/a/OwnA";
            writeClass(dirA, ownA, simpleClass(ownA));
            URL urlA = dirA.toUri().toURL();

            SharedModClasspath shared =
                    new SharedModClasspath(ModClassLoader.class.getClassLoader(), List.of());
            shared.addUrl(urlA);
            ModClassLoader loaderA = new ModClassLoader("a", new URL[]{urlA},
                    ModClassLoader.class.getClassLoader());
            loaderA.setSharedClasspath(shared);

            Class<?> loaded = loaderA.loadClass("com.weloader.synth.a.OwnA");
            TestSuite.recordCheck(loaded != null, "自有优先：自有类可被 per-mod 加载器加载");
            TestSuite.recordCheck(loaded != null && loaded.getClassLoader() == loaderA,
                    "自有优先：自有类由 per-mod 加载器定义，未落共享加载器");
        } finally {
            deleteRecursively(tmp);
        }
    }

    // ---------- 2. 跨模组可见：A 经共享集合加载 B 的类，B 由共享加载器定义 ----------

    private static void checkCrossModVisibility() throws Exception {
        Path tmp = Files.createTempDirectory("shared-classpath-cross");
        try {
            Path dirA = tmp.resolve("a");
            Path dirB = tmp.resolve("b");
            Files.createDirectories(dirA);
            Files.createDirectories(dirB);
            String ownA = "com/weloader/synth/a/OwnA";
            String sharedB = "com/weloader/synth/b/SharedB";
            writeClass(dirA, ownA, simpleClass(ownA));
            writeClass(dirB, sharedB, simpleClass(sharedB));

            SharedModClasspath shared =
                    new SharedModClasspath(ModClassLoader.class.getClassLoader(), List.of());
            shared.addUrl(dirA.toUri().toURL());
            shared.addUrl(dirB.toUri().toURL());

            ModClassLoader loaderA = new ModClassLoader("a",
                    new URL[]{dirA.toUri().toURL()}, ModClassLoader.class.getClassLoader());
            loaderA.setSharedClasspath(shared);

            Class<?> b = loaderA.loadClass("com.weloader.synth.b.SharedB");
            TestSuite.recordCheck(b != null, "跨模组：A 的 per-mod 加载器经共享集合加载 B 的类");
            TestSuite.recordCheck(b != null && b.getClassLoader() == shared.asClassLoader(),
                    "跨模组：B 类由共享加载器定义，per-mod 加载器不重复 define");
        } finally {
            deleteRecursively(tmp);
        }
    }

    // ---------- 3. 不存在的 intermediary 名不命中共享集合，回落父链翻译路径 ----------

    private static void checkIntermediaryFallbackStillParentChain() throws Exception {
        Path tmp = Files.createTempDirectory("shared-classpath-fallback");
        try {
            Path dirA = tmp.resolve("a");
            Files.createDirectories(dirA);
            String ownA = "com/weloader/synth/a/OwnA";
            writeClass(dirA, ownA, simpleClass(ownA));

            SharedModClasspath shared =
                    new SharedModClasspath(ModClassLoader.class.getClassLoader(), List.of());
            shared.addUrl(dirA.toUri().toURL());
            ModClassLoader loaderA = new ModClassLoader("a",
                    new URL[]{dirA.toUri().toURL()}, ModClassLoader.class.getClassLoader());
            loaderA.setSharedClasspath(shared);

            boolean cnfe = false;
            try {
                loaderA.loadClass("net.minecraft.class_1234");
            } catch (ClassNotFoundException e) {
                cnfe = true;
            }
            TestSuite.recordCheck(cnfe,
                    "不存在的 intermediary 名不命中共享集合，回落父委派/翻译路径并抛 CNFE");
        } finally {
            deleteRecursively(tmp);
        }
    }

    // ---------- 4. 门禁 throwaway 父链接所属加载器，自有接口 / 自有超类可见 ----------

    private static void checkGateOwnInterfaceVisibility() throws Exception {
        Path tmp = Files.createTempDirectory("shared-classpath-gate");
        try {
            Path dirG = tmp.resolve("g");
            Files.createDirectories(dirG);
            String iface = "com/weloader/synth/gate/OwnIface";
            String base = "com/weloader/synth/gate/OwnBase";
            String impl = "com/weloader/synth/gate/OwnImpl";
            writeClass(dirG, iface, simpleInterface(iface));
            writeClass(dirG, base, simpleClass(base));
            writeClass(dirG, impl,
                    implClass(impl, base, new String[]{iface}));

            ModClassLoader owner = new ModClassLoader("gate-own",
                    new URL[]{dirG.toUri().toURL()}, ModClassLoader.class.getClassLoader());

            Class<?> ifaceCls = owner.loadClass("com.weloader.synth.gate.OwnIface");
            TestSuite.recordCheck(ifaceCls != null,
                    "门禁所属加载器可解析自有接口（自有 URL 内资源可见）");

            AsmValidityGate gate = new AsmValidityGate();
            gate.setParentClassLoader(owner);
            ValidityResult result = gate.validate(
                    Files.readAllBytes(dirG.resolve(impl + ".class")));
            TestSuite.recordCheck(result.passed(),
                    "门禁 throwaway 父链绑定所属加载器，自有接口/超类可见，结构校验通过: "
                            + result.reasons());
        } finally {
            deleteRecursively(tmp);
        }
    }

    // ---------- 合成字节码工具 ----------

    private static byte[] simpleClass(String internalName) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internalName, null, "java/lang/Object", null);
        MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(1, 1);
        ctor.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] simpleInterface(String internalName) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT,
                internalName, null, "java/lang/Object", null);
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] implClass(String internalName, String superName, String[] interfaces) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internalName, null, superName, interfaces);
        MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, superName, "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(1, 1);
        ctor.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static void writeClass(Path dir, String internalName, byte[] bytes) throws Exception {
        Path file = dir.resolve(internalName + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
    }

    private static void deleteRecursively(Path root) throws Exception {
        if (!Files.exists(root)) {
            return;
        }
        Files.walk(root)
                .sorted((a, b) -> b.compareTo(a))
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                        // 临时目录清理失败忽略
                    }
                });
    }
}
