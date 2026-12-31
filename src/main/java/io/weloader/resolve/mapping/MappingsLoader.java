package io.weloader.resolve.mapping;

import io.weloader.exception.ModParseException;
import io.weloader.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * intermediary tiny v2 与 Mojang client-mappings 装载器：本地优先、离线不联网、取不到安全降级空模型。
 *
 * <p>装载顺序（{@link #loadTiny()} / {@link #loadNamed()}）：</p>
 * <ol>
 *   <li>系统属性显式指向的映射文件（tiny: {@code weloader.intermediary.mappings}；
 *       client-mappings: {@code weloader.client.mappings}）；</li>
 *   <li>本地 mc-sdk 约定目录下的 {@code mappings/mappings.tiny} 与 {@code client-mappings.txt}
 *       （根目录可由 {@code weloader.mcSdk.dir} 系统属性或 {@code MC_SDK_DIR} 环境变量覆盖）；</li>
 *   <li>tiny 段仅当未处于离线模式时，按需从 Fabric maven 坐标
 *       {@code net.fabricmc:intermediary:<version>:v2} 的 jar 内读取 {@code mappings/mappings.tiny}。</li>
 * </ol>
 *
 * <p>红线：真实 MC 映射 blob 不随源码 / 主 jar / dist / wiki 再分发；本类只在运行时从本地
 * 缓存或受控 maven 坐标读取，仓库内不放置任何真实映射样本。解析失败、文件缺失、网络不可达
 * 一律返回 {@code null}，由 {@link MappingRegistry} 登记空模型并留痕，绝不把异常抛到 MC 主线程。</p>
 *
 * <p>三向联接：tiny 段提供 intermediary↔obf；client-mappings 段提供 obf↔named；两段在
 * {@link MappingRegistry} 内以 obf 内部名汇合。任一段缺失安全降级空表，不阻断另一段查询。</p>
 */
final class MappingsLoader {

    /** Fabric intermediary maven 坐标组名 / 产物名。 */
    private static final String MAVEN_GROUP = "net.fabricmc";
    private static final String MAVEN_ARTIFACT = "intermediary";
    private static final String MAVEN_BASE = "https://maven.fabricmc.net/";
    private static final String TINY_ENTRY = "mappings/mappings.tiny";
    private static final String CLIENT_MAPPINGS_NAME = "client-mappings.txt";

    /** 系统属性：显式指向 mappings.tiny 路径。 */
    static final String PROP_MAPPINGS_FILE = "weloader.intermediary.mappings";
    /** 系统属性：显式指向 client-mappings.txt 路径。 */
    static final String PROP_CLIENT_MAPPINGS_FILE = "weloader.client.mappings";
    /** 系统属性：mc-sdk 根目录（其子目录按版本约定存放 mappings/mappings.tiny）。 */
    static final String PROP_MC_SDK_DIR = "weloader.mcSdk.dir";
    /** 环境变量：mc-sdk 根目录（属性缺省时回退）。 */
    static final String ENV_MC_SDK_DIR = "MC_SDK_DIR";

    private MappingsLoader() {
    }

    /**
     * 装载 intermediary ↔ obf tiny 模型：本地优先 → 非离线按需联网。
     *
     * @return 解析后的模型；任何来源不可用 / 解析失败返回 {@code null}（调用方降级空模型）
     */
    static TinyMappings loadTiny() {
        Path explicit = explicitFile();
        if (explicit != null) {
            TinyMappings parsed = parseTinyFile(explicit);
            if (parsed != null) {
                return parsed;
            }
        }

        Path local = locateLocalMappings();
        if (local != null) {
            TinyMappings parsed = parseTinyFile(local);
            if (parsed != null) {
                return parsed;
            }
        }

        if (!isOffline()) {
            TinyMappings downloaded = downloadIntermediary(guessVersion());
            if (downloaded != null) {
                return downloaded;
            }
        }
        return null;
    }

    /**
     * 装载 obf ↔ named client-mappings 模型：本地优先；离线 / 缺失安全降级空模型。
     *
     * @return 解析后的 named 模型；任何来源不可用 / 解析失败返回 {@code null}（调用方降级空模型）
     */
    static NamedMappings loadNamed() {
        Path explicit = explicitClientFile();
        if (explicit != null) {
            NamedMappings parsed = parseNamedFile(explicit);
            if (parsed != null) {
                return parsed;
            }
        }

        Path local = locateLocalClientMappings();
        if (local != null) {
            NamedMappings parsed = parseNamedFile(local);
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 本地来源
    // ------------------------------------------------------------------

    private static Path explicitFile() {
        String prop = System.getProperty(PROP_MAPPINGS_FILE);
        if (prop == null || prop.isBlank()) {
            return null;
        }
        Path p = Paths.get(prop);
        return Files.isRegularFile(p) ? p : null;
    }

    private static Path explicitClientFile() {
        String prop = System.getProperty(PROP_CLIENT_MAPPINGS_FILE);
        if (prop == null || prop.isBlank()) {
            return null;
        }
        Path p = Paths.get(prop);
        return Files.isRegularFile(p) ? p : null;
    }

    /**
     * 在 mc-sdk 约定目录内查找 {@code mappings/mappings.tiny}。
     *
     * <p>候选根目录：{@code weloader.mcSdk.dir} 属性 → {@code MC_SDK_DIR} 环境变量 →
     * 工作目录下 {@code mc-sdk} 与上级 {@code ../mc-sdk}；版本子目录做一层通配查找。</p>
     */
    private static Path locateLocalMappings() {
        String configured = System.getProperty(PROP_MC_SDK_DIR, System.getenv(ENV_MC_SDK_DIR));
        if (configured != null && !configured.isBlank()) {
            Path hit = findInSdkRoot(Paths.get(configured));
            if (hit != null) {
                return hit;
            }
        }
        String[] relativeRoots = {"mc-sdk", "../mc-sdk"};
        for (String rel : relativeRoots) {
            Path root = Paths.get(rel);
            if (Files.isDirectory(root)) {
                Path hit = findInSdkRoot(root);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static Path findInSdkRoot(Path root) {
        if (!Files.isDirectory(root)) {
            return null;
        }
        // 约定：<root>/<version>/mappings/mappings.tiny，其次 <root>/mappings/mappings.tiny
        Path direct = root.resolve("mappings").resolve("mappings.tiny");
        if (Files.isRegularFile(direct)) {
            return direct;
        }
        try (var versions = Files.list(root)) {
            var it = versions.iterator();
            while (it.hasNext()) {
                Path versionDir = it.next();
                if (Files.isDirectory(versionDir)) {
                    Path candidate = versionDir.resolve("mappings").resolve("mappings.tiny");
                    if (Files.isRegularFile(candidate)) {
                        return candidate;
                    }
                }
            }
        } catch (IOException ignored) {
            // 列举失败按本地不可用处理，继续降级
        }
        return null;
    }

    /**
     * 在 mc-sdk 约定目录内查找 {@code client-mappings.txt}（直接根目录或版本子目录）。
     */
    private static Path locateLocalClientMappings() {
        String configured = System.getProperty(PROP_MC_SDK_DIR, System.getenv(ENV_MC_SDK_DIR));
        if (configured != null && !configured.isBlank()) {
            Path hit = findClientInSdkRoot(Paths.get(configured));
            if (hit != null) {
                return hit;
            }
        }
        String[] relativeRoots = {"mc-sdk", "../mc-sdk"};
        for (String rel : relativeRoots) {
            Path root = Paths.get(rel);
            if (Files.isDirectory(root)) {
                Path hit = findClientInSdkRoot(root);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static Path findClientInSdkRoot(Path root) {
        if (!Files.isDirectory(root)) {
            return null;
        }
        Path direct = root.resolve(CLIENT_MAPPINGS_NAME);
        if (Files.isRegularFile(direct)) {
            return direct;
        }
        try (var versions = Files.list(root)) {
            var it = versions.iterator();
            while (it.hasNext()) {
                Path versionDir = it.next();
                if (Files.isDirectory(versionDir)) {
                    Path candidate = versionDir.resolve(CLIENT_MAPPINGS_NAME);
                    if (Files.isRegularFile(candidate)) {
                        return candidate;
                    }
                }
            }
        } catch (IOException ignored) {
            // 列举失败按本地不可用处理，继续降级
        }
        return null;
    }

    private static TinyMappings parseTinyFile(Path file) {
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            TinyMappings mappings = TinyV2Parser.parse(text);
            if (mappings.classCount() == 0) {
                Log.warn("映射文件未解析出类条目: " + file);
                return null;
            }
            return mappings;
        } catch (IOException | ModParseException e) {
            Log.warn("映射文件解析失败，已跳过该来源: " + file + "（"
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()) + "）");
            return null;
        }
    }

    private static NamedMappings parseNamedFile(Path file) {
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            NamedMappings mappings = MojangClientMappingsParser.parse(text);
            if (mappings.classCount() == 0) {
                Log.warn("client-mappings 文件未解析出类条目: " + file);
                return null;
            }
            return mappings;
        } catch (IOException | ModParseException e) {
            Log.warn("client-mappings 解析失败，已跳过该来源: " + file + "（"
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()) + "）");
            return null;
        }
    }

    // ------------------------------------------------------------------
    // 受控 maven 来源（仅非离线）
    // ------------------------------------------------------------------

    private static TinyMappings downloadIntermediary(String version) {
        String jarUrl = MAVEN_BASE + MAVEN_GROUP.replace('.', '/') + "/" + MAVEN_ARTIFACT + "/"
                + version + "/" + MAVEN_ARTIFACT + "-" + version + "-v2.jar";
        Log.info("尝试从受控 maven 坐标读取 intermediary 映射: " + jarUrl);
        Path tmp;
        try {
            tmp = Files.createTempFile("intermediary-", ".jar");
            URLConnection connection = new URL(jarUrl).openConnection();
            connection.setConnectTimeout(5_000);
            connection.setReadTimeout(5_000);
            try (InputStream in = connection.getInputStream()) {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            Log.warn("intermediary 下载失败，已降级: "
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            return null;
        }
        try (JarFile jar = new JarFile(tmp.toFile())) {
            JarEntry entry = jar.getJarEntry(TINY_ENTRY);
            if (entry == null) {
                Log.warn("intermediary jar 内缺少条目: " + TINY_ENTRY);
                return null;
            }
            try (InputStream in = jar.getInputStream(entry)) {
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                TinyMappings mappings = TinyV2Parser.parse(text);
                return mappings.classCount() == 0 ? null : mappings;
            }
        } catch (IOException | ModParseException e) {
            Log.warn("intermediary 映射联网来源不可用，已降级: "
                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            return null;
        } finally {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException ignored) {
                // 临时文件清理失败不阻断加载
            }
        }
    }

    private static String guessVersion() {
        String version = System.getProperty("weloader.gameVersion");
        if (version == null || version.isBlank()) {
            version = "1.20.1";
        }
        return version;
    }

    // ------------------------------------------------------------------
    // 离线判定
    // ------------------------------------------------------------------

    /**
     * 离线模式：环境变量 {@code WE_LOADER_OFFLINE=1} 或系统属性 {@code weloader.offline=1/true}。
     * 离线模式下本装载器不发起任何网络请求。
     */
    static boolean isOffline() {
        String env = System.getenv("WE_LOADER_OFFLINE");
        if ("1".equals(env)) {
            return true;
        }
        String prop = System.getProperty("weloader.offline");
        return "1".equals(prop) || "true".equalsIgnoreCase(prop);
    }
}
