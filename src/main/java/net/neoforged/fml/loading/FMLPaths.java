package net.neoforged.fml.loading;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * FML 关键路径枚举门面。对应上游 1.20.1
 * {@code net.minecraftforge.fml.loading.FMLPaths}。
 *
 * <p>自研兼容实现：枚举常量与访问器签名按 1.20.1 上游源码对齐；环境句柄
 * （{@code IEnvironment}）未在本地建模，{@link #setup(Object)} 以 {@code Object} 占位，
 * 目录创建/解析链路 BLOCKED-on-real-MC。</p>
 */
public enum FMLPaths {

    /** 游戏目录。 */
    GAMEDIR,
    /** mods 目录。 */
    MODSDIR("mods"),
    /** config 目录。 */
    CONFIGDIR("config"),
    /** FML 配置文件。 */
    FMLCONFIG(false, CONFIGDIR, "fml.toml");

    private final Path relativePath;
    private final boolean isDirectory;
    private Path absolutePath;

    FMLPaths() {
        this("");
    }

    FMLPaths(String... path) {
        this.relativePath = Paths.get(path[0], java.util.Arrays.copyOfRange(path, 1, path.length));
        this.isDirectory = true;
    }

    FMLPaths(boolean isDir, FMLPaths parent, String... path) {
        this.relativePath = parent.relativePath.resolve(Paths.get(path[0],
                java.util.Arrays.copyOfRange(path, 1, path.length)));
        this.isDirectory = isDir;
    }

    /**
     * 从环境句柄初始化根路径。
     *
     * @param env 环境句柄（IEnvironment 占位，待复核）
     */
    public static void setup(Object env) {
        // 真实环境属性读取 BLOCKED-on-real-MC
    }

    /**
     * 按根路径解析全部绝对路径并按需建目录。
     *
     * @param rootPath 游戏根路径
     */
    public static void loadAbsolutePaths(Path rootPath) {
        // 真实目录创建 BLOCKED-on-real-MC
    }

    /**
     * 在游戏目录下解析并按需创建相对路径。
     *
     * @param path 相对路径
     * @return 游戏目录内的绝对路径
     */
    public static Path getOrCreateGameRelativePath(Path path) {
        return path;
    }

    /**
     * @return 相对路径
     */
    public Path relative() {
        return relativePath;
    }

    /**
     * @return 绝对路径；未初始化返回 null
     */
    public Path get() {
        return absolutePath;
    }
}
