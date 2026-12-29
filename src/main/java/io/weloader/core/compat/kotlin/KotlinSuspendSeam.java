package io.weloader.core.compat.kotlin;

import java.lang.reflect.Method;

/**
 * Kotlin 挂起函数（{@code suspend}）签名识别接缝。
 *
 * <p>编译产物约定：Kotlin {@code suspend} 方法在 JVM 签名上追加一个尾参
 * {@code kotlin.coroutines.Continuation}，返回类型退化为 {@code Object}（协程状态机由
 * Continuation 驱动）。本接缝在解析层识别该签名位并标注是否为挂起入口。</p>
 *
 * <p>真实挂起 / 恢复（协程状态机推进、挂起点挂起、回调恢复）依赖 Kotlin 运行时与协程调度器，
 * 无头环境无法验证，标 {@code BLOCKED-on-real-MC}：本层只做签名位标注，不生成协程代理、
 * 不驱动恢复。</p>
 */
public final class KotlinSuspendSeam {

    /** Continuation 尾参的二进制类名。 */
    public static final String CONTINUATION_CLASS = "kotlin.coroutines.Continuation";

    /** Continuation 尾参的 JVM 描述符。 */
    public static final String CONTINUATION_DESCRIPTOR = "L" + CONTINUATION_CLASS.replace('.', '/') + ";";

    private KotlinSuspendSeam() {
    }

    /**
     * 签名判定结果。
     *
     * @param suspend 是否识别为挂起函数
     * @param note    判定说明
     */
    public record SuspendResult(boolean suspend, String note) {
    }

    /**
     * 反射方法签名判定：尾参类型为 Continuation 即标注为挂起入口。
     *
     * @param method 待判定方法；null 返回非挂起
     * @return 判定结果
     */
    public static SuspendResult inspect(Method method) {
        if (method == null) {
            return new SuspendResult(false, "方法句柄为空");
        }
        Class<?>[] params = method.getParameterTypes();
        if (params.length == 0) {
            return new SuspendResult(false, "无参数，非 suspend 签名");
        }
        Class<?> last = params[params.length - 1];
        if (CONTINUATION_CLASS.equals(last.getCanonicalName())
                || CONTINUATION_CLASS.equals(last.getName())) {
            return new SuspendResult(true, "尾参为 Continuation，识别为 suspend 入口");
        }
        return new SuspendResult(false, "尾参非 Continuation，非 suspend 签名");
    }

    /**
     * 方法描述符判定（class 模型/字节码接缝用，不反射加载类）。
     *
     * @param descriptor JVM 方法描述符，如 {@code (ILkotlin/coroutines/Continuation;)Ljava/lang/Object;}
     * @return 判定结果
     */
    public static SuspendResult inspectDescriptor(String descriptor) {
        if (descriptor == null || descriptor.isBlank()) {
            return new SuspendResult(false, "描述符为空");
        }
        int open = descriptor.indexOf('(');
        int close = descriptor.indexOf(')');
        if (open < 0 || close <= open) {
            return new SuspendResult(false, "描述符结构非法: " + descriptor);
        }
        String params = descriptor.substring(open + 1, close);
        if (params.contains(CONTINUATION_DESCRIPTOR)) {
            return new SuspendResult(true, "描述符含 Continuation 尾参，识别为 suspend 入口");
        }
        return new SuspendResult(false, "描述符不含 Continuation，非 suspend 签名");
    }

    /**
     * 真实协程挂起/恢复是否已接入。恒为 {@code false}（BLOCKED-on-real-MC）。
     *
     * @return false
     */
    public static boolean isSuspendExecutionEnabled() {
        return false;
    }
}
