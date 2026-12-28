package net.neoforged.fml;

import io.weloader.core.compat.CompatRegistry;
import io.weloader.core.compat.neoforge.NeoModContainer;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * 模组加载上下文门面。对应 FML {@code net.neoforged.fml.ModLoadingContext}。
 *
 * <p>成员依据 fmlcore-1.20.1 javap 事实补齐；配置注册签名中的 {@code ModConfig.Type}/
 * {@code IConfigSpec} 类型未取得复核，以 {@code Object} 占位；扩展点取值链路待真实 MC
 * 链路复核（BLOCKED-on-real-MC）。</p>
 */
public final class ModLoadingContext {

    private static final ModLoadingContext INSTANCE = new ModLoadingContext();
    private static final ThreadLocal<ModContainer> ACTIVE_OVERRIDE = new ThreadLocal<>();

    private ModLoadingContext() {
    }

    /**
     * @return 上下文门面单例
     */
    public static ModLoadingContext get() {
        return INSTANCE;
    }

    /**
     * 设置当前线程活跃容器。
     *
     * @param container 活跃容器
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
     * @return 当前活跃容器，无则返回空
     */
    public Optional<ModContainer> getActiveContainer() {
        ModContainer override = ACTIVE_OVERRIDE.get();
        if (override != null) {
            return Optional.of(override);
        }
        return CompatRegistry.activeContainer().map(NeoModContainer::new);
    }

    /**
     * @return 活跃模组命名空间；无活跃容器返回空串
     */
    public String getActiveNamespace() {
        return getActiveContainer().map(ModContainer::getNamespace).orElse("");
    }

    /**
     * 注册扩展点（转发到活跃容器）。
     *
     * @param type     扩展点类型
     * @param supplier 扩展点供应商
     */
    public void registerExtensionPoint(Class<?> type, Supplier<?> supplier) {
        getActiveContainer().ifPresent(c -> c.registerExtensionPoint(type, supplier));
    }

    /**
     * 注册模组配置（配置类型待复核，占位 Object）。
     *
     * @param type   配置类型
     * @param spec   配置规范
     * @param name   配置名
     */
    public void registerConfig(Object type, Object spec, String name) {
        // 配置登记链路 BLOCKED-on-real-MC：当前仅记录调用位，不接入真实配置树
    }

    /**
     * 注册模组配置（配置类型待复核，占位 Object）。
     *
     * @param type 配置类型
     * @param spec 配置规范
     */
    public void registerConfig(Object type, Object spec) {
        registerConfig(type, spec, null);
    }

    /**
     * 取活跃容器的当前扩展点（取值链路待复核）。
     *
     * @param <T> 扩展点类型
     * @return 恒返回 {@code null} 占位，真实扩展点解析 BLOCKED-on-real-MC
     */
    public <T> T extension() {
        return null;
    }
}
