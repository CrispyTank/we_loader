package io.weloader.inject;

import io.weloader.classloader.ModClassLoader;
import io.weloader.mod.LoadStage;
import io.weloader.mod.ModMetadata;
import io.weloader.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 注入器注册表：持有已注册的 {@link WeaveInjector}，并按固定时机向其派发回调。
 *
 * <p>调用顺序与注册顺序一致；单个注入器抛错被记录后隔离，不影响其余注入器。
 * 1.0 不内置任何注入器，注册表仅作为 weave 注入层的挂载钩子位。</p>
 */
public final class InjectorRegistry {

    private final List<WeaveInjector> injectors = new ArrayList<>();

    /**
     * 注册一个注入器。
     *
     * @param injector 注入器实例
     */
    public void register(WeaveInjector injector) {
        if (injector != null) {
            injectors.add(injector);
            Log.info("注册注入器: " + injector.getId());
        }
    }

    /**
     * @return 已注册注入器不可变列表
     */
    public List<WeaveInjector> getInjectors() {
        return Collections.unmodifiableList(new ArrayList<>(injectors));
    }

    /**
     * CONSTRUCT 阶段派发：类加载器创建后、入口类加载前。
     *
     * @param classLoader 模组类加载器
     * @param metadata    模组元数据
     */
    public void dispatchConstruct(ModClassLoader classLoader, ModMetadata metadata) {
        InjectContext context = new InjectContext(classLoader, metadata, LoadStage.CONSTRUCT);
        for (WeaveInjector injector : snapshot()) {
            try {
                injector.onModConstruct(context);
            } catch (Throwable t) {
                Log.error("注入器 [" + injector.getId() + "] CONSTRUCT 钩子失败，已隔离: " + t.getMessage());
            }
        }
    }

    /**
     * 生命周期阶段派发：每个阶段广播后调用。
     *
     * @param stage 当前阶段
     */
    public void dispatchStage(LoadStage stage) {
        for (WeaveInjector injector : snapshot()) {
            try {
                injector.onStage(stage);
            } catch (Throwable t) {
                Log.error("注入器 [" + injector.getId() + "] 阶段钩子失败，已隔离: " + t.getMessage());
            }
        }
    }

    /**
     * 关闭全部注入器。
     */
    public void closeAll() {
        for (WeaveInjector injector : snapshot()) {
            try {
                injector.close();
            } catch (Throwable t) {
                Log.warn("注入器 [" + injector.getId() + "] 关闭失败: " + t.getMessage());
            }
        }
    }

    private List<WeaveInjector> snapshot() {
        synchronized (injectors) {
            return new ArrayList<>(injectors);
        }
    }
}
