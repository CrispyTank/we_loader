package io.weloader.inject;

import io.weloader.mod.LoadStage;

/**
 * 注入层 SPI 扩展点（预留）。
 *
 * <p>后续接入名为 <b>weave</b> 的全新 Mixin 注入层时，由 weave 侧实现本接口，
 * 并通过 {@link InjectorRegistry#register(WeaveInjector)} 注册到加载器。
 * 1.0 阶段不做任何真实字节码织入 / Mixin 字节码改写，本接口仅固定挂载时机、
 * 调用顺序与上下文契约，使后续 weave 能按该接口手动适配接入。</p>
 *
 * <h3>挂载时机与调用顺序</h3>
 * <ol>
 *   <li>{@link #onModConstruct(InjectContext)}：CONSTRUCT 阶段，模组隔离类加载器
 *       创建之后、模组入口类被加载之前调用；此时可拿到模组类加载器与元数据，
 *       作为后续类字节码转换的挂载点。按注入器注册顺序逐个调用。</li>
 *   <li>{@link #onStage(LoadStage)}：每个生命周期阶段（CONSTRUCT → PRE_INIT → INIT
 *       → POST_INIT → READY）广播事件之后调用一次，传入当前阶段；按注册顺序逐个调用。</li>
 *   <li>{@link #close()}：加载器关闭钩子中调用，释放注入器持有的资源。</li>
 * </ol>
 *
 * <p>接口方法均为默认空实现，注入器只需关心自己需要的时机。</p>
 */
public interface WeaveInjector {

    /**
     * @return 注入器唯一 id（排障与日志用）
     */
    String getId();

    /**
     * CONSTRUCT 阶段挂载时机：类加载器创建后、入口类加载前。
     *
     * @param context 模组注入上下文（类加载器、元数据、阶段）
     */
    default void onModConstruct(InjectContext context) {
        // 预留：weave 注入器在此挂接类加载转换
    }

    /**
     * 生命周期阶段钩子：每个阶段广播后调用。
     *
     * @param stage 当前生命周期阶段
     */
    default void onStage(LoadStage stage) {
        // 预留：weave 注入器可按阶段执行织入准备
    }

    /**
     * 关闭钩子：加载器退出时释放资源。
     */
    default void close() {
        // 预留：释放注入器资源
    }
}
