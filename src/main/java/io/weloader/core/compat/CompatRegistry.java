package io.weloader.core.compat;

import io.weloader.mod.ModContainer;
import io.weloader.mod.ModState;
import io.weloader.util.Log;
import net.fabricmc.loader.api.ObjectShare;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 兼容层运行时注册表：在加载器核心侧持有已加载模组的 {@link ModContainer}，
 * 供 Fabric / NeoForge 门面（shim）按模组 id 查询。
 *
 * <p>本类属于加载器内部实现，不对模组直接暴露；模组只可见上游包名下的门面接口。
 * 同一模组在入口实例化与生命周期回调期间由 {@link #setActive(String)} 标注当前线程活跃模组，
 * 供上下文敏感的门面（如 FML 上下文）取到自身容器。</p>
 */
public final class CompatRegistry {

    private static final Map<String, ModContainer> BY_ID = new LinkedHashMap<>();
    private static final ThreadLocal<String> ACTIVE = new ThreadLocal<>();
    private static Path gameDir;
    private static Path configDir;
    private static final ObjectShare OBJECT_SHARE = new ObjectShare();
    private static volatile String[] launchArguments = new String[0];

    private CompatRegistry() {
    }

    /**
     * 登记一个已加载模组容器。
     *
     * <p>登记只记录发现 / 解析结果；门面是否把该容器视为「已成功加载」由状态位判定
     * （{@link #isSuccessfullyLoaded(ModState)}），发现、解析、失败、关闭状态不算已加载。</p>
     *
     * @param container 模组容器
     */
    public static void register(ModContainer container) {
        if (container == null) {
            return;
        }
        BY_ID.put(container.getMetadata().getId(), container);
    }

    /**
     * 状态判定：仅 {@link ModState#LOADED}（类已加载、实例已创建）与
     * {@link ModState#INITIALIZED}（生命周期初始化完成）视为成功加载；
     * {@link ModState#DISCOVERED}/{@link ModState#RESOLVED}/{@link ModState#FAILED}/
     * {@link ModState#CLOSED} 不算。
     *
     * @param state 容器状态；null 视为未成功
     * @return 是否处于成功加载状态
     */
    public static boolean isSuccessfullyLoaded(ModState state) {
        return state == ModState.LOADED || state == ModState.INITIALIZED;
    }

    /**
     * 按 id 查询容器（原始登记视图，不按状态过滤）。
     *
     * @param modId 模组 id
     * @return 容器，不存在返回空
     */
    public static Optional<ModContainer> byId(String modId) {
        if (modId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_ID.get(modId));
    }

    /**
     * 按 id 查询「成功加载」状态的容器；未成功（发现 / 解析 / 失败 / 关闭）返回空。
     *
     * @param modId 模组 id
     * @return 成功状态容器，不存在或未成功返回空
     */
    public static Optional<ModContainer> successfulById(String modId) {
        return byId(modId).filter(c -> isSuccessfullyLoaded(c.getState()));
    }

    /**
     * @return 全部已登记容器（原始登记视图，加载顺序）
     */
    public static List<ModContainer> all() {
        return new ArrayList<>(BY_ID.values());
    }

    /**
     * @return 仅处于「成功加载」状态的容器（加载顺序）；门面枚举 / 入口派发使用本视图。
     */
    public static List<ModContainer> successfulAll() {
        List<ModContainer> result = new ArrayList<>();
        for (ModContainer c : BY_ID.values()) {
            if (isSuccessfullyLoaded(c.getState())) {
                result.add(c);
            }
        }
        return result;
    }

    /**
     * @param modId 模组 id
     * @return 是否成功加载（仅 LOADED / INITIALIZED 算 true）
     */
    public static boolean isLoaded(String modId) {
        return modId != null && successfulById(modId).isPresent();
    }

    /**
     * 标注当前线程活跃模组 id。
     *
     * @param modId 模组 id，null 清除
     */
    public static void setActive(String modId) {
        if (modId == null) {
            ACTIVE.remove();
        } else {
            ACTIVE.set(modId);
        }
    }

    /**
     * @return 当前线程活跃模组 id，无则返回 null
     */
    public static String activeId() {
        return ACTIVE.get();
    }

    /**
     * @return 当前线程活跃容器，无则返回空
     */
    public static Optional<ModContainer> activeContainer() {
        String id = ACTIVE.get();
        return id == null ? Optional.empty() : byId(id);
    }

    /**
     * 设置游戏目录与配置目录（门面 getGameDir / getConfigDir 用）。
     *
     * <p>拿到真实 gameDir 后把日志接收器重指到 MC 游戏目录：bootstrap 阶段 gameDir 可能
     * 尚未确定，此处是 Main 装配阶段才确定 gameDir 的重接点位。</p>
     *
     * @param gameDir   游戏目录
     * @param configDir 配置目录
     */
    public static void setPaths(Path gameDir, Path configDir) {
        CompatRegistry.gameDir = gameDir;
        CompatRegistry.configDir = configDir;
        if (gameDir != null) {
            Log.reinitFileSink(gameDir, null);
        }
    }

    /**
     * @return 游戏目录；未显式登记时按 {@code gameDir}/{@code weloader.gameDir} 系统属性解析，
     * 再回落 {@code user.dir} 的绝对路径（门面 {@code getGameDir()} 不得返回 null）
     */
    public static Path gameDir() {
        if (gameDir != null) {
            return gameDir;
        }
        String prop = System.getProperty("gameDir",
                System.getProperty("weloader.gameDir", System.getProperty("user.dir", ".")));
        return Paths.get(prop).toAbsolutePath();
    }

    /**
     * @return 配置目录；未显式登记时回落游戏目录下 {@code config/}（门面 {@code getConfigDir()} 不得返回 null）
     */
    public static Path configDir() {
        if (configDir != null) {
            return configDir;
        }
        return gameDir().resolve("config");
    }

    /**
     * @return 全局跨模组共享对象表
     */
    public static ObjectShare objectShare() {
        return OBJECT_SHARE;
    }

    /**
     * 记录启动参数（门面 {@code getLaunchArguments} 用）。
     *
     * @param args 启动参数
     */
    public static void setLaunchArguments(String[] args) {
        launchArguments = args == null ? new String[0] : Arrays.copyOf(args, args.length);
    }

    /**
     * @return 启动参数数组（副本）
     */
    public static String[] launchArguments() {
        return Arrays.copyOf(launchArguments, launchArguments.length);
    }

    /**
     * 清空登记与活跃标记（关闭钩子调用）。
     */
    public static void clear() {
        BY_ID.clear();
        ACTIVE.remove();
        OBJECT_SHARE.clear();
        launchArguments = new String[0];
    }
}
