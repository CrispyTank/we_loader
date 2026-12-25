package io.weloader.bootstrap;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 启动参数解析。
 *
 * <p>支持形态：{@code --mods <dir>}、{@code --mods=<dir>}、
 * {@code --game-version <ver>}、{@code --game-version=<ver>}；
 * 模组目录缺省为 {@code ./mods}，游戏版本缺省为 {@code 1.20.1}。</p>
 */
public final class ArgsParser {

    private final Path modsDir;
    private final String gameVersion;

    private ArgsParser(Path modsDir, String gameVersion) {
        this.modsDir = modsDir;
        this.gameVersion = gameVersion;
    }

    /**
     * 解析命令行参数。
     *
     * @param args 命令行参数
     * @return 解析结果
     */
    public static ArgsParser parse(String[] args) {
        Path modsDir = Paths.get("mods");
        String gameVersion = "1.20.1";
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
                }
            }
        }
        return new ArgsParser(modsDir, gameVersion);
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
}
