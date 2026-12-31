package net.fabricmc.loader.api;

import io.weloader.core.compat.fabric.FabricLoaderAdapter;
import net.fabricmc.api.EnvType;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Fabric Loader 兼容门面。对应 Fabric Loader 0.16.14 API
 * {@code net.fabricmc.loader.api.FabricLoader}。
 *
 * <p>对齐上游：本类型在 0.16.14 中是 <b>interface</b>（不是 class）。模组字节码常量池里
 * 对 {@code getModContainer(id)} 等句柄记录为 InterfaceMethodref；门面若声明为 concrete
 * class，句柄类型与被解析类型不一致，会导致静态句柄/方法引用解析隔离。因此本接口与上游
 * 保持一致，真实实现挂在内部适配器 {@link FabricLoaderAdapter}（单例），由适配器把
 * 数据方法委托给内部 {@code io.weloader.core.compat.CompatRegistry} 的已登记容器/元数据。</p>
 *
 * <p>自研兼容实现（非 Fabric Loader 分发）：未实现的能力（mod 发现回调、真实映射解析、
 * 游戏实例等）在调用时返回空集合/安全默认值，不在模组主线程抛异常。</p>
 */
public interface FabricLoader {

    /**
     * 返回门面单例。对齐上游：静态方法挂在接口上，返回内部适配器实例。
     *
     * @return 加载器门面单例
     */
    static FabricLoader getInstance() {
        return FabricLoaderAdapter.INSTANCE;
    }

    /**
     * 按 entrypoint key 取入口实例列表（不含容器）。
     *
     * @param key  entrypoint key（main/client/server/preLaunch 等）
     * @param type 入口实例类型
     * @param <T>  入口点类型
     * @return 匹配类型的入口实例列表
     */
    <T> List<T> getEntrypoints(String key, Class<T> type);

    /**
     * 按入口点类型返回入口点容器。
     *
     * @param key  entrypoint key（上游签名位 {@code entrypointType}）
     * @param type 入口点实例类型
     * @param <T>  入口点类型
     * @return 入口点容器列表
     */
    <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type);

    /**
     * 对每个入口实例执行回调；单实例异常被隔离记录，不中断其余入口。
     *
     * @param key      entrypoint key
     * @param type     入口实例类型
     * @param invoker  回调
     * @param <T>      入口点类型
     */
    <T> void invokeEntrypoints(String key, Class<T> type, Consumer<? super T> invoker);

    /**
     * @return 全局跨模组共享对象表
     */
    ObjectShare getObjectShare();

    /**
     * @return 当前映射解析器；无头链路无真实映射表时返回安全占位空实现（C5 已知缺口）
     */
    MappingResolver getMappingResolver();

    /**
     * 按 id 查询模组容器。
     *
     * @param modId 模组 id
     * @return 容器门面，不存在返回空
     */
    Optional<ModContainer> getModContainer(String modId);

    /**
     * @return 全部已加载模组容器门面
     */
    Collection<ModContainer> getAllMods();

    /**
     * @param modId 模组 id
     * @return 模组是否已加载
     */
    boolean isModLoaded(String modId);

    /**
     * @return 是否开发环境；无头链路按生产环境返回 false
     */
    boolean isDevelopmentEnvironment();

    /**
     * @return 运行环境侧别；无头链路无真实环境感知时安全默认 CLIENT
     */
    EnvType getEnvironmentType();

    /**
     * @return 当前游戏实例；无头链路不持有真实游戏对象，返回 null（C5 已知缺口）
     * @deprecated 上游标记实验性，不建议模组使用
     */
    @Deprecated
    Object getGameInstance();

    /**
     * @return 游戏目录，未设置返回 null
     */
    Path getGameDir();

    /**
     * @return 游戏目录 File 视图；未设置返回 null
     * @deprecated 上游已弃用，保留兼容；新代码用 {@link #getGameDir()}
     */
    @Deprecated
    java.io.File getGameDirectory();

    /**
     * @return 配置目录，未设置返回 null
     */
    Path getConfigDir();

    /**
     * @return 配置目录 File 视图；未设置返回 null
     * @deprecated 上游已弃用，保留兼容；新代码用 {@link #getConfigDir()}
     */
    @Deprecated
    java.io.File getConfigDirectory();

    /**
     * @param sanitize 是否抹除令牌等敏感信息（壳内保留参数，不做脱敏处理）
     * @return 启动参数数组；未记录返回空数组
     */
    String[] getLaunchArguments(boolean sanitize);
}
