package io.weloader.bootstrap;

import io.weloader.util.Log;

import java.lang.instrument.Instrumentation;
import java.nio.file.Paths;

/**
 * Java Agent 入口形态：配合 {@code -javaagent:we-loader-<版本>.jar=mods目录} 使用。
 *
 * <p>Agent 参数即模组目录路径；缺省为 {@code ./mods}。Agent 形态保存 Instrumentation
 * 并注册单条 weave 管线 JVM transformer，随后完成加载器引导。</p>
 */
public final class AgentEntry {

    private AgentEntry() {
    }

    /**
     *  premain：JVM 启动前挂载。
     *
     * @param agentArgs    Agent 参数（模组目录）
     * @param instrumentation  Instrumentation 实例
     */
    public static void premain(String agentArgs, Instrumentation instrumentation) {
        AgentRuntime.attach(instrumentation);
        boot(agentArgs);
    }

    /**
     * agentmain：运行期挂载。
     *
     * @param agentArgs    Agent 参数（模组目录）
     * @param instrumentation  Instrumentation 实例
     */
    public static void agentmain(String agentArgs, Instrumentation instrumentation) {
        AgentRuntime.attach(instrumentation);
        boot(agentArgs);
    }

    private static void boot(String agentArgs) {
        String modsDir = (agentArgs == null || agentArgs.isBlank()) ? "mods" : agentArgs;
        // 游戏版本优先取系统属性 -Dweloader.gameVersion=<ver>；缺省回落 1.20.1 基线。
        String gameVersion = System.getProperty("weloader.gameVersion", "1.20.1");
        Log.setStage("BOOT");
        // 启动早期初始化启动日志文件落盘；游戏目录按系统属性/user.dir 解析，失败回落控制台。
        Log.initFileSink(null, null);
        Log.info("Java Agent 形态挂载，模组目录: " + modsDir + "，游戏版本: " + gameVersion);
        LoaderLauncher.launch(Paths.get(modsDir), gameVersion);
    }
}
