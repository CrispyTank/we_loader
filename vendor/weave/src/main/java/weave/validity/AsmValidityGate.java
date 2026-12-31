package weave.validity;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;

import java.util.ArrayList;
import java.util.List;

/**
 * ASM-backed validity gate: parses the transformed bytes and defines them in a
 * throwaway class loader, collecting any structural or definition failure as
 * ordered reasons. Behavior paths run only after {@link ValidityResult#passed()}
 * is {@code true}.
 *
 * <p>The gate performs an ASM structural parse plus a {@code defineClass} in a
 * throwaway loader; full JVM verifier exercise at first method use is noted as
 * a residual in the W-1.0 findings.</p>
 *
 * <p>Parent seam: the throwaway loader's parent defaults to the class loader that
 * loaded this gate. When the loader owning the mod bytes is reachable from the
 * host (e.g. the WE Loader {@code ModClassLoader}, which can delegate to the
 * MC parent chain), it can be bound via {@link #setParentClassLoader(ClassLoader)}
 * so the throwaway loader can resolve referenced MC types instead of failing
 * definition purely because its isolated parent cannot see them. A definition
 * failure inside the isolated loader is recorded separately from an ASM
 * structural parse failure; the gate never relaxes the structural legality
 * check to make a class pass.</p>
 *
 * @since 17
 */
public final class AsmValidityGate implements ValidityGate {

    /** 可选父加载器接缝；null 回落 {@link AsmValidityGate} 自身加载器。 */
    private volatile ClassLoader parentClassLoader;

    /**
     * 构造默认门禁：throwaway loader 父加载器为本门禁类加载器。
     */
    public AsmValidityGate() {
    }

    /**
     * 绑定 throwaway loader 的父加载器（可委派到 MC 父链的加载器接缝）。
     *
     * @param parent 父加载器；null 回落默认门禁类加载器
     */
    public void setParentClassLoader(ClassLoader parent) {
        this.parentClassLoader = parent;
    }

    @Override
    public ValidityResult validate(byte[] transformedBytes) {
        List<String> reasons = new ArrayList<>();
        if (transformedBytes == null || transformedBytes.length == 0) {
            return ValidityResult.fail(List.of("transformed bytes are empty"));
        }

        ClassReader reader;
        try {
            reader = new ClassReader(transformedBytes);
        } catch (RuntimeException e) {
            return ValidityResult.fail(List.of("class parse failure: " + e.getMessage()));
        }

        boolean structuralRejected = false;
        try {
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (RuntimeException e) {
            structuralRejected = true;
            reasons.add("class structure rejected: " + e.getMessage());
        }

        String binaryName = reader.getClassName().replace('/', '.');
        try {
            ClassLoader parent = parentClassLoader != null
                    ? parentClassLoader : AsmValidityGate.class.getClassLoader();
            ThrowawayLoader loader = new ThrowawayLoader(parent);
            Class<?> defined = loader.define(binaryName, transformedBytes);
            if (defined == null) {
                reasons.add("throwaway loader did not define " + binaryName);
            }
        } catch (Throwable t) {
            // 定义期失败与结构解析失败分开留痕：隔离 loader 父委派解析不到 MC 类型
            // 不等同于模组字节码非法。最深层因果链异常单独展开。
            Throwable root = unwrapRoot(t);
            String rootTag = root == t ? "definition" : "definition(root cause)";
            reasons.add("throwaway " + rootTag + " failure for " + binaryName + ": "
                    + t.getClass().getSimpleName() + ": " + t.getMessage());
            if (root != t) {
                reasons.add("root cause: " + root.getClass().getName() + ": " + root.getMessage());
            }
        }

        // 结构解析被拒仍按非法字节码处理；仅定义期失败不放宽结构合法性判定。
        if (structuralRejected) {
            return ValidityResult.fail(reasons);
        }
        return reasons.isEmpty() ? ValidityResult.pass() : ValidityResult.fail(reasons);
    }

    /** 沿因果链展开到最深层异常；无因果链时返回原始异常。 */
    private static Throwable unwrapRoot(Throwable t) {
        Throwable current = t;
        while (current != null && current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }

    /**
     * Throwaway loader that exposes {@code defineClass} for the gate check.
     */
    private static final class ThrowawayLoader extends ClassLoader {

        ThrowawayLoader(ClassLoader parent) {
            super(parent);
        }

        Class<?> define(String name, byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
