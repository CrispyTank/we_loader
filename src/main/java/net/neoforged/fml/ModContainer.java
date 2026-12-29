package net.neoforged.fml;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.IModBusEvent;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * NeoForge 模组容器门面。对应上游 {@code net.neoforged.fml.ModContainer}。
 *
 * <p>自研兼容实现：上游为抽象类，本门面以接口形态对齐公开成员；扩展点 / 配置 / 事件派发
 * 内部留痕，真实绑定 MC 运行时标 BLOCKED-on-real-MC。</p>
 */
public interface ModContainer {

    /**
     * @return 模组 id
     */
    String getModId();

    /**
     * @return 模组资源命名空间
     */
    String getNamespace();

    /**
     * @return 模组信息门面
     */
    ModInfo getModInfo();

    /**
     * 取自定义扩展点。
     *
     * @param point 扩展点类型
     * @param <T>   扩展点值类型
     * @return 扩展点实例，未注册返回空
     */
    <T extends IExtensionPoint> Optional<T> getCustomExtension(Class<T> point);

    /**
     * 注册扩展点（直接给定实例）。
     *
     * @param point     扩展点类型
     * @param extension 扩展点实例
     * @param <T>       扩展点值类型
     */
    <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, T extension);

    /**
     * 注册扩展点（延迟供应商）。
     *
     * @param point     扩展点类型
     * @param supplier  扩展点供应商，取值时再求值
     * @param <T>       扩展点值类型
     */
    <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, Supplier<T> supplier);

    /**
     * 登记模组配置（默认文件名）。
     *
     * @param type   配置类型
     * @param spec   配置规范
     */
    void registerConfig(ModConfig.Type type, IConfigSpec spec);

    /**
     * 登记模组配置（指定文件名）。
     *
     * @param type     配置类型
     * @param spec     配置规范
     * @param fileName 覆盖文件名
     */
    void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName);

    /**
     * @return 本模组的私有事件总线；无总线返回 null
     */
    IEventBus getEventBus();

    /**
     * 向本模组总线派发事件。
     *
     * @param e   事件
     * @param <T> 事件类型
     */
    <T extends Event & IModBusEvent> void acceptEvent(T e);

    /**
     * 以指定优先级向本模组总线派发事件。
     *
     * @param phase 优先级
     * @param e     事件
     * @param <T>   事件类型
     */
    <T extends Event & IModBusEvent> void acceptEvent(EventPriority phase, T e);

    // ---- 遗留别名（旧 1.20.1 包装层使用，fml-main 上游无对应方法；保留供兼容层调用） ----

    /**
     * @return 当前加载阶段（遗留；返回类型待复核，占位 Object）
     */
    default Object getCurrentState() {
        return null;
    }

    /**
     * 判断本容器是否包装给定模组实例（遗留）。
     *
     * @param mod 模组实例
     * @return 匹配返回 true
     */
    default boolean matches(Object mod) {
        return false;
    }

    /**
     * @return 包装的模组主类实例（遗留）
     */
    default Object getMod() {
        return null;
    }
}
