package io.weloader.bootstrap;

import io.weloader.core.ActiveLoaderHolder;
import io.weloader.core.ModLoader;
import io.weloader.exception.WeLoaderException;
import io.weloader.inject.profile.VersionProfiles;
import io.weloader.integrate.weave.WeaveAdapter;
import io.weloader.util.Log;

import java.nio.file.Path;

/**
 * WE Loader 主启动类。
 *
 * <p>引导顺序：解析参数 → 发现模组 → 解析依赖 → 类加载/实例化 → 五阶段生命周期 → 注册关闭钩子。
 * 任何 {@link WeLoaderException} 都会被记录模组 id 与原因后以非零退出码结束。</p>
 *
 * <p>支持两种接入形态：独立主类 {@link #main(String[])} 与 Java Agent 入口
 * （见 {@link AgentEntry}）。</p>
 */
public final class LoaderLauncher {

    private LoaderLauncher() {
    }

    /**
     * 独立主类入口。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        ArgsParser parsed = ArgsParser.parse(args);
        // main 参数里解析出的游戏目录经覆盖接缝传入，供 Log 后续 resolveGameDir 命中。
        if (parsed.getGameDir() != null) {
            Log.setGameDirOverride(parsed.getGameDir());
        }
        int exitCode = launch(parsed.getModsDir(), parsed.getGameVersion());
        System.exit(exitCode);
    }

    /**
     * 以编程方式启动加载器（供 Agent 入口与测试复用）。
     *
     * @param modsDir     模组目录
     * @param gameVersion 游戏版本
     * @return 退出码：0 成功，1 失败
     */
    public static int launch(Path modsDir, String gameVersion) {
        Log.setStage("BOOT");
        // 启动早期初始化启动日志文件落盘；游戏目录按系统属性/user.dir 解析，失败回落控制台。
        Log.initFileSink(null, null);
        VersionProfiles.activate(gameVersion);
        Log.info("WE Loader 启动，模组目录: " + modsDir + "，游戏版本: " + gameVersion);
        ModLoader loader = new ModLoader(modsDir, gameVersion);
        ActiveLoaderHolder.register(loader);
        // bootstrap 装配：把 weave 适配器注册到注入器注册表（SPI 挂载路径）
        WeaveAdapter.attachTo(loader.getInjectorRegistry());
        try {
            loader.run();
            Runtime.getRuntime().addShutdownHook(new Thread(loader::shutdown, "weloader-shutdown"));
        } catch (WeLoaderException e) {
            Log.error("加载失败: " + e.getMessage());
            return 1;
        } catch (Throwable t) {
            Log.error("加载器内部错误: " + t.getMessage());
            return 1;
        }
        return 0;
    }
}
