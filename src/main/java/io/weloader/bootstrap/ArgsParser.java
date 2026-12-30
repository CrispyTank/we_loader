package io.weloader.bootstrap;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 启动参数解析。
 *
 * <p>支持形态：{@code --mods <dir>}、{@code --mods=<dir>}、
 * {@code --game-version <ver>}、{@code --game-version=<ver>}、
 * {@code --gameDir <dir>}、{@code --gameDir=<dir>}、
 * {@code --game-dir <dir>}、{@code --game-dir=<dir>}（{@code --game-dir} 与
 * {@code --gameDir} 等价）；模组目录缺省为 {@code ./mods}，游戏版本缺省为 {@code 1.20.1}。</p>
 *
 * <p>Agent 参数形态下 agentArgs 是单个字符串，按空白切分后复用同一解析逻辑；裸 token
 * （不以 {@code --} 开头）视为模组目录，兼容旧版「agent 参数直接传 mods 目录」的用法。</p>
 */
public final class ArgsParser {

    private final Path modsDir;
    private final String gameVersion;
    private final Path gameDir;

    private ArgsParser(Path modsDir, String gameVersion, Path gameDir) {
        this.modsDir = modsDir;
        this.gameVersion = gameVersion;
        this.gameDir = gameDir;
    }

    /**
     * 解析命令行参数（main 形态参数数组）。
     *
     * @param args 命令行参数
     * @return 解析结果
     */
    public static ArgsParser parse(String[] args) {
        Path modsDir = Paths.get("mods");
        String gameVersion = "1.20.1";
        Path gameDir = null;
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if (arg.startsWith("--mods=")) {
                    modsDir = Paths.get(arg.substring("--mods=".length()));
                } else if ("--mods".equals(arg) && i + 1 < args.length) {
                    modsDir = Paths.get(args[++i]);
                } else if (arg.startsWith("--game-version=")) {
                    gameVersion = arg.substring("--game-version=".length());
                } else if ("--game-version".equals(arg) && i + 1 < args.length) {
                    gameVersion = args[++i];
                } else if (arg.startsWith("--gameDir=")) {
                    gameDir = Paths.get(arg.substring("--gameDir=".length()));
                } else if ("--gameDir".equals(arg) && i + 1 < args.length) {
                    gameDir = Paths.get(args[++i]);
                } else if (arg.startsWith("--game-dir=")) {
                    gameDir = Paths.get(arg.substring("--game-dir=".length()));
                } else if ("--game-dir".equals(arg) && i + 1 < args.length) {
                    gameDir = Paths.get(args[++i]);
                } else if (!arg.startsWith("--")) {
                    // 裸 token 视为模组目录（兼容 agent 参数直接传 mods 路径的旧用法）
                    modsDir = Paths.get(arg);
                }
            }
        }
        return new ArgsParser(modsDir, gameVersion, gameDir);
    }

    /**
     * 解析 Agent 参数字符串（premain/agentmain 的单个 agentArgs）。
     *
     * @param agentArgs Agent 参数字符串，可为 null/空白
     * @return 解析结果
     */
    public static ArgsParser parse(String agentArgs) {
        if (agentArgs == null || agentArgs.isBlank()) {
            return parse((String[]) null);
        }
        return parse(agentArgs.trim().split("\\s+"));
    }

    /**
     * @return 模组目录
     */
    public Path getModsDir() {
        return modsDir;
    }

    /**
     * @return 游戏版本
     */
    public String getGameVersion() {
        return gameVersion;
    }

    /**
     * @return 启动参数解析出的游戏目录；未提供返回 null
     */
    public Path getGameDir() {
        return gameDir;
    }
}
