package io.weloader.test;

import io.weloader.compat.neoforge.NeoForgeMetadataParser;
import io.weloader.compat.we.WeNativeMetadataParser;
import io.weloader.core.resource.ResourceAccessor;
import io.weloader.mod.ModMetadata;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NeoForge TOML / WE 原生 JSON 元数据 {@code jars} 段解析离线校验：对象 {@code file} 与纯字符串
 * 双形态进入嵌套 jar 列表；空段/非法条目降级为空表或跳过，不抛错。
 * 目录形态模组内嵌 jar 的实际挂载仍走 ModLoader 暂存链路，目录形态跳过限制见交付说明。
 */
public final class NestedJarsMetadataChecks {

    private NestedJarsMetadataChecks() {
    }

    public static void run() {
        checkNeoForgeTomlJars();
        checkWeJsonJars();
        checkEmptyAndIllegalDegrade();
    }

    /** NeoForge TOML：字符串数组形态进入嵌套 jar 列表。 */
    private static void checkNeoForgeTomlJars() {
        String toml = "modId = \"neoforge-mod\"\n"
                + "version = \"1.0.0\"\n"
                + "jars = [\"libs/a.jar\", \"libs/b.jar\"]\n";
        ModMetadata meta = NeoForgeMetadataParser.parse(memory(
                "META-INF/neoforge.mods.toml", toml));
        TestSuite.recordCheck(meta.getNestedJars().equals(List.of("libs/a.jar", "libs/b.jar")),
                "NeoForge TOML jars 字符串条目进入嵌套 jar 列表，实际 " + meta.getNestedJars());
    }

    /** WE JSON：对象 file 与纯字符串混合形态进入嵌套 jar 列表。 */
    private static void checkWeJsonJars() {
        String json = "{\n"
                + "  \"id\": \"we-mod\",\n"
                + "  \"jars\": [{\"file\": \"libs/c.jar\"}, \"libs/d.jar\"]\n"
                + "}";
        ModMetadata meta = WeNativeMetadataParser.parse(memory("we.mod.json", json));
        TestSuite.recordCheck(meta.getNestedJars().equals(List.of("libs/c.jar", "libs/d.jar")),
                "WE JSON jars 对象/字符串条目进入嵌套 jar 列表，实际 " + meta.getNestedJars());
    }

    /** 空段/非法类型/空白条目：降级为空表或跳过，不抛异常。 */
    private static void checkEmptyAndIllegalDegrade() {
        String emptyToml = "modId = \"neoforge-mod\"\n"
                + "jars = \"not-a-list\"\n";
        ModMetadata neo = NeoForgeMetadataParser.parse(memory(
                "META-INF/neoforge.mods.toml", emptyToml));
        TestSuite.recordCheck(neo.getNestedJars().isEmpty(),
                "NeoForge jars 非数组时降级为空嵌套 jar 列表");

        // TOML 内嵌表对象形态在当前 Toml 解析器退化为原始串：按非法条目跳过，纯字符串保留。
        String objFormToml = "modId = \"neoforge-mod\"\n"
                + "jars = [{ file = \"libs/a.jar\" }, \"libs/b.jar\"]\n";
        ModMetadata neoObj = NeoForgeMetadataParser.parse(memory(
                "META-INF/neoforge.mods.toml", objFormToml));
        TestSuite.recordCheck(neoObj.getNestedJars().equals(List.of("libs/b.jar")),
                "NeoForge TOML 内嵌表对象条目安全跳过，纯字符串保留，实际 " + neoObj.getNestedJars());

        String illegalJson = "{\n"
                + "  \"id\": \"we-mod\",\n"
                + "  \"jars\": [123, {\"file\": \"   \"}, {\"other\": \"x\"}]\n"
                + "}";
        ModMetadata we = WeNativeMetadataParser.parse(memory("we.mod.json", illegalJson));
        TestSuite.recordCheck(we.getNestedJars().isEmpty(),
                "WE JSON jars 非法/空白条目全部跳过，嵌套 jar 列表为空，实际 " + we.getNestedJars());
    }

    private static ResourceAccessor memory(String path, String text) {
        Map<String, byte[]> entries = new HashMap<>();
        entries.put(path, text.getBytes(StandardCharsets.UTF_8));
        return new ResourceAccessor() {
            @Override
            public Set<String> entries() {
                return entries.keySet();
            }

            @Override
            public boolean exists(String p) {
                return entries.containsKey(p);
            }

            @Override
            public byte[] read(String p) {
                return entries.get(p);
            }
        };
    }
}
