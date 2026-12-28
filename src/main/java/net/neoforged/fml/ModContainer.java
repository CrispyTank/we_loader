package net.neoforged.fml;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * NeoForge 模组容器门面。对应 FML {@code net.neoforged.fml.ModContainer}。
 *
 * <p>公开成员依据 fmlcore-1.20.1-47.0.43 javap 事实（见 EVIDENCE.md §2）补齐；
 * 扩展点 / 配置 / 扫描记录相关类型（{@code IExtensionPoint}、{@code ModConfig}、
 * {@code IConfigEvent}、{@code ModLoadingStage}）未取得二进制复核，门面以 {@code Object}/
 * 泛型占位，访问器语义标待复核，真实落地 BLOCKED-on-real-MC。</p>
 */
public interface ModContainer {

    /**
     * @return 模组 id
     */
    String getModId();

    /**
     * @return 模组命名空间（javap 事实；与 modId 的精确差异待复核）
     */
    String getNamespace();

    /**
     * @return 当前加载阶段；返回类型 {@code ModLoadingStage} 待复核，占位为 Object
     */
    Object getCurrentState();

    /**
     * @return 模组信息门面
     */
    ModInfo getModInfo();

    /**
     * 取自定义扩展点。
     *
     * @param type 扩展点类型
     * @param <T>  扩展点值类型
     * @return 扩展点实例，未注册返回空
     */
    <T> Optional<T> getCustomExtension(Class<?> type);

    /**
     * 注册扩展点。
     *
     * @param type     扩展点类型
     * @param supplier 扩展点实例供应商
     */
    void registerExtensionPoint(Class<?> type, Supplier<?> supplier);

    /**
     * 登记模组配置（配置类型 {@code ModConfig} 待复核，占位 Object）。
     *
     * @param config 配置对象
     */
    void addConfig(Object config);

    /**
     * 派发配置事件（事件类型 {@code IConfigEvent} 待复核，占位 Object）。
     *
     * @param event 配置事件
     */
    void dispatchConfigEvent(Object event);

    /**
     * 判断本容器是否包装给定模组实例。
     *
     * @param mod 模组实例
     * @return 匹配返回 true
     */
    boolean matches(Object mod);

    /**
     * @return 包装的模组主类实例
     */
    Object getMod();
}
