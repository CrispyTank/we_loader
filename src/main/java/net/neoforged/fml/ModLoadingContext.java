package net.neoforged.fml;

import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.neoforge.NeoModContainer;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * 模组加载上下文门面。对应上游 {@code net.neoforged.fml.ModLoadingContext}。
 *
 * <p>自研兼容实现：按线程绑定活跃容器；扩展点 / 配置登记转发到活跃容器，真实绑定 MC
 * 运行时标 BLOCKED-on-real-MC。</p>
 */
public final class ModLoadingContext {

    private static final ModLoadingContext INSTANCE = new ModLoadingContext();
    private static final ThreadLocal<ModContainer> ACTIVE_OVERRIDE = new ThreadLocal<>();

    private ModLoadingContext() {
    }

    /**
     * @return 上下文门面单例（上游为 ThreadLocal 每线程实例；当前按单例承载）
     */
    public static ModLoadingContext get() {
        return INSTANCE;
    }

    /**
     * 设置当前线程活跃容器。
     *
     * @param container 活跃容器；null 表示清除
     */
    public void setActiveContainer(ModContainer container) {
        if (container == null) {
            ACTIVE_OVERRIDE.remove();
            CompatRegistry.setActive(null);
            return;
        }
        ACTIVE_OVERRIDE.set(container);
        if (container instanceof NeoModContainer neo) {
            CompatRegistry.setActive(neo.getDelegate().getMetadata().getId());
        }
    }

    /**
     * @return 当前活跃容器；无则返回 null
     */
    public ModContainer getActiveContainer() {
        ModContainer override = ACTIVE_OVERRIDE.get();
        if (override != null) {
            return override;
        }
        return CompatRegistry.activeContainer().map(NeoModContainer::new).orElse(null);
    }

    /**
     * @return 活跃模组命名空间；无活跃容器返回空串
     */
    public String getActiveNamespace() {
        ModContainer c = getActiveContainer();
        return c == null ? "" : c.getNamespace();
    }

    /**
     * 注册扩展点（转发到活跃容器）。
     *
     * @param point    扩展点类型
     * @param supplier 扩展点供应商
     * @param <T>      扩展点值类型
     */
    public <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, Supplier<T> supplier) {
        ModContainer c = getActiveContainer();
        if (c != null) {
            c.registerExtensionPoint(point, supplier);
        }
    }

    /**
     * 登记模组配置（遗留；上游登记入口在 {@link ModContainer}）。
     *
     * @param type 配置类型
     * @param spec 配置规范
     */
    public void registerConfig(ModConfig.Type type, IConfigSpec spec) {
        ModContainer c = getActiveContainer();
        if (c != null) {
            c.registerConfig(type, spec);
        }
    }

    /**
     * 登记模组配置（遗留；指定文件名）。
     *
     * @param type     配置类型
     * @param spec     配置规范
     * @param fileName 覆盖文件名
     */
    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        ModContainer c = getActiveContainer();
        if (c != null) {
            c.registerConfig(type, spec, fileName);
        }
    }

    /**
     * 内部可选容器访问器（兼容层使用）。
     *
     * @return 活跃容器可选包装
     */
    public Optional<ModContainer> activeContainerOptional() {
        return Optional.ofNullable(getActiveContainer());
    }
}
