package io.weloader.inject;

import io.weloader.classloader.ModClassLoader;
import io.weloader.mod.LoadStage;
import io.weloader.mod.ModMetadata;

/**
 * 注入器挂载上下文：向 {@link WeaveInjector} 暴露模组类加载器、元数据与当前阶段。
 *
 * <p>1.0 为只读上下文；后续 weave 接入时如需转换字节码，可在此扩展类加载转换钩子位。</p>
 */
public final class InjectContext {

    private final ModClassLoader classLoader;
    private final ModMetadata metadata;
    private final LoadStage stage;

    /**
     * 构造上下文。
     *
     * @param classLoader 模组隔离类加载器
     * @param metadata   模组元数据
     * @param stage      当前生命周期阶段
     */
    public InjectContext(ModClassLoader classLoader, ModMetadata metadata, LoadStage stage) {
        this.classLoader = classLoader;
        this.metadata = metadata;
        this.stage = stage;
    }

    /**
     * @return 模组隔离类加载器
     */
    public ModClassLoader getClassLoader() {
        return classLoader;
    }

    /**
     * @return 模组元数据
     */
    public ModMetadata getMetadata() {
        return metadata;
    }

    /**
     * @return 当前生命周期阶段
     */
    public LoadStage getStage() {
        return stage;
    }
}
