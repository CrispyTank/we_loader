package io.weloader.mod;

import io.weloader.api.context.ModContext;
import io.weloader.classloader.ModClassLoader;

import java.nio.file.Path;

/**
 * 模组运行时容器：封装元数据、隔离类加载器、实例对象、上下文与状态。
 */
public final class ModContainer {

    private final ModMetadata metadata;
    private final ModClassLoader classLoader;
    private final Path source;
    private Class<?> mainClass;
    private Object instance;
    private ModContext context;
    private ModState state;

    /**
     * 构造容器。
     *
     * @param metadata    元数据
     * @param classLoader 隔离类加载器
     * @param source      来源 jar / 目录路径
     */
    public ModContainer(ModMetadata metadata, ModClassLoader classLoader, Path source) {
        this.metadata = metadata;
        this.classLoader = classLoader;
        this.source = source;
        this.state = ModState.DISCOVERED;
    }

    /**
     * @return 元数据
     */
    public ModMetadata getMetadata() {
        return metadata;
    }

    /**
     * @return 隔离类加载器
     */
    public ModClassLoader getClassLoader() {
        return classLoader;
    }

    /**
     * @return 来源路径
     */
    public Path getSource() {
        return source;
    }

    /**
     * @return 模组主类
     */
    public Class<?> getMainClass() {
        return mainClass;
    }

    /**
     * @param mainClass 模组主类
     */
    public void setMainClass(Class<?> mainClass) {
        this.mainClass = mainClass;
    }

    /**
     * @return 模组实例
     */
    public Object getInstance() {
        return instance;
    }

    /**
     * @param instance 模组实例
     */
    public void setInstance(Object instance) {
        this.instance = instance;
    }

    /**
     * @return 模组上下文
     */
    public ModContext getContext() {
        return context;
    }

    /**
     * @param context 模组上下文
     */
    public void setContext(ModContext context) {
        this.context = context;
    }

    /**
     * @return 当前状态
     */
    public ModState getState() {
        return state;
    }

    /**
     * @param state 新状态
     */
    public void setState(ModState state) {
        this.state = state;
    }
}
