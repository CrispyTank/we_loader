package io.weloader.test;

import io.weloader.core.ModLoader;
import io.weloader.core.aw.AccessWidenerModel;
import io.weloader.core.aw.AccessWidenerParser;
import io.weloader.core.aw.AccessWidenerRegistry;
import io.weloader.core.aw.AccessWidenerTransformer;
import io.weloader.core.aw.AwRewriteAction;
import io.weloader.core.aw.AccessWidenerEntry;
import io.weloader.core.resource.DirResourceAccessor;
import io.weloader.compat.fabric.FabricMetadataParser;
import io.weloader.mod.ModMetadata;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * AW 真实链路离线校验：跨模组聚合、注册表驱动转换器挂载、链上字节回读、未命中直通、
 * 元数据发现接入、命名空间解析安全跳过。真实 MC 类上的父类可见性/桥接方法/接口默认方法
 * 兼容性仍为 BLOCKED-on-real-MC，不在本 harness 冒充已验。
 */
public final class AccessWidenerLinkChecks {

    private AccessWidenerLinkChecks() {
    }

    public static void run() throws Exception {
        checkRegistryAggregation();
        checkRealChainRewriteAndPassthrough();
        checkDiscoveryEndToEnd();
        checkNamespaceResolverSkip();
        checkRenameSeam();
    }

    // ---------- 1. 跨模组聚合：去重 / 叠加 / 留痕 ----------

    private static void checkRegistryAggregation() {
        AccessWidenerRegistry registry = new AccessWidenerRegistry();

        String modA = "accessWidener v2 named\n"
                + "accessible class com/example/Foo\n"
                + "accessible field com/example/Foo f Z\n"
                + "extendable method com/example/Foo m ()V\n";
        String modB = "accessWidener v2 named\n"
                + "accessible field com/example/Foo f Z\n"               // 与 A 完全重复 → DUP
                + "mutable field com/example/Foo f Z\n"               // 同成员不同访问器 → COEXIST
                + "accessible class com/example/Bar\n";
        registry.addSource("mod-a", AccessWidenerParser.parse(modA));
        registry.addSource("mod-b", AccessWidenerParser.parse(modB));

        TestSuite.recordCheck(registry.entryCount() == 5,
                "聚合去重后条目数为 5（重复字段条目去重一次），实际 " + registry.entryCount());
        TestSuite.recordCheck(registry.getSourceModIds().equals(List.of("mod-a", "mod-b")),
                "聚合来源模组记录齐全");

        List<AccessWidenerRegistry.MergeTrace> traces = registry.getTraces();
        TestSuite.recordCheck(traces.stream().anyMatch(t -> "DUP".equals(t.kind())),
                "完全重复条目归并留痕 DUP");
        TestSuite.recordCheck(traces.stream().anyMatch(t -> "COEXIST".equals(t.kind())),
                "同成员不同访问器叠加留痕 COEXIST");

        AccessWidenerModel merged = registry.aggregatedModel();
        TestSuite.recordCheck(merged.declaresOwner("com/example/Foo"), "聚合模型命中 Foo");
        TestSuite.recordCheck(merged.declaresOwner("com/example/Bar"), "聚合模型命中 Bar");
        TestSuite.recordCheck(merged.entriesForOwner("com/example/Bar").size() == 1,
                "Bar 仅聚合到一条类条目");
    }

    // ---------- 2. 注册表驱动转换器：命中加宽回读 + 未命中直通 ----------

    private static void checkRealChainRewriteAndPassthrough() {
        AccessWidenerRegistry registry = new AccessWidenerRegistry();
        String aw = "accessWidener v2 named\n"
                + "accessible class com/example/Foo\n"
                + "accessible field com/example/Foo f Z\n"
                + "mutable field com/example/Foo f Z\n"
                + "extendable method com/example/Foo m ()V\n"
                + "accessible class com/example/Bar\n";
        registry.addSource("link-mod", AccessWidenerParser.parse(aw));

        AccessWidenerTransformer transformer = new AccessWidenerTransformer(registry);
        // 真实链路挂载：已挂加载器且模型非空
        transformer.markMounted(true);
        TestSuite.recordCheck(transformer.isRealBytecodeRewriteEnabled(),
                "挂载后真实 AW 改写链路反映为启用");

        byte[] foo = syntheticFooClass();
        byte[] rewritten = transformer.transform("com/example/Foo", foo,
                AccessWidenerLinkChecks.class.getClassLoader());
        Flags after = readFlags(rewritten);
        TestSuite.recordCheck((after.classAccess & Opcodes.ACC_PUBLIC) != 0,
                "链上 Foo 类提升为 public（回读）");
        TestSuite.recordCheck((after.fieldAccess("f", "Z") & Opcodes.ACC_PUBLIC) != 0,
                "链上 Foo 字段提升为 public（回读）");
        TestSuite.recordCheck((after.fieldAccess("f", "Z") & Opcodes.ACC_FINAL) == 0,
                "链上 Foo 字段剥离 final（回读）");
        TestSuite.recordCheck((after.methodAccess("m", "()V") & Opcodes.ACC_PUBLIC) != 0,
                "链上 Foo 方法提升为 public（回读）");
        TestSuite.recordCheck((after.methodAccess("m", "()V") & Opcodes.ACC_FINAL) == 0,
                "链上 Foo 方法剥离 final（回读）");

        // 未命中类：字节直通，逐字节一致
        byte[] bar = syntheticBarClass();
        byte[] passthrough = transformer.transform("com/example/Other", bar,
                AccessWidenerLinkChecks.class.getClassLoader());
        TestSuite.recordCheck(Arrays.equals(bar, passthrough), "未命中类字节直通不被改写");

        // 多模组聚合条目都能命中：Bar 类条目来自同一聚合模型
        TestSuite.recordCheck(transformer.getTouchedOwners().contains("com/example/Foo"),
                "转换器命中 Foo 留痕");
    }

    // ---------- 3. 元数据发现接入：fabric.mod.json accessWidener 字段读取并聚合 ----------

    private static void checkDiscoveryEndToEnd() throws Exception {
        Path tmp = Files.createTempDirectory("aw-discovery-probe");
        try {
            Path modDir = tmp.resolve("aw-mod");
            Files.createDirectories(modDir);
            Files.writeString(modDir.resolve("fabric.mod.json"),
                    "{\n"
                            + "  \"id\": \"aw-mod\",\n"
                            + "  \"name\": \"AW 探针\",\n"
                            + "  \"version\": \"1.0.0\",\n"
                            + "  \"accessWidener\": \"mods.aw\"\n"
                            + "}",
                    StandardCharsets.UTF_8);
            Files.writeString(modDir.resolve("mods.aw"),
                    "accessWidener v2 named\n"
                            + "accessible class com/example/Foo\n"
                            + "accessible field com/example/Foo f Z\n",
                    StandardCharsets.UTF_8);

            // 元数据层：Fabric 解析出 AW 资源路径
            ModMetadata meta = FabricMetadataParser.parse(new DirResourceAccessor(modDir));
            TestSuite.recordCheck("mods.aw".equals(meta.getAccessWidener()),
                    "fabric.mod.json 的 accessWidener 字段解析到元数据");

            ModLoader loader = new ModLoader(tmp, "1.20.1");
            loader.discover();
            try {
                TestSuite.recordCheck(loader.getAwRegistry().entryCount() == 2,
                        "discover 阶段把模组 AW 资源聚合到共享注册表（2 条目），实际 "
                                + loader.getAwRegistry().entryCount());
                TestSuite.recordCheck(loader.getAwRegistry().getSourceModIds().contains("aw-mod"),
                        "聚合注册表记录来源模组 aw-mod");
                TestSuite.recordCheck(loader.getAwTransformer().isRealBytecodeRewriteEnabled(),
                        "discover 挂载后共享 AW 转换器反映为启用");
            } finally {
                loader.shutdown();
            }
        } finally {
            deleteRecursively(tmp);
        }
    }

    // ---------- 4. 命名空间解析：解析失败安全跳过并留痕，不抛裸异常 ----------

    private static void checkNamespaceResolverSkip() {
        AccessWidenerRegistry registry = new AccessWidenerRegistry();
        registry.addSource("ns-mod", AccessWidenerParser.parse(
                "accessWidener v2 named\naccessible class com/example/Foo\n"));
        AccessWidenerTransformer transformer = new AccessWidenerTransformer(registry);
        transformer.markMounted(true);
        // 解析器对 Foo 返回 null（解析不到），其余恒等
        transformer.setNameResolver(name -> "com/example/Foo".equals(name) ? null : name);

        byte[] foo = syntheticFooClass();
        byte[] out = transformer.transform("com/example/Foo", foo,
                AccessWidenerLinkChecks.class.getClassLoader());
        TestSuite.recordCheck(Arrays.equals(foo, out), "命名空间解析失败时目标安全直通不改写");
        TestSuite.recordCheck(transformer.getActionTraces().stream()
                .anyMatch(t -> t.detail() != null && t.detail().contains("命名空间解析失败")),
                "解析失败目标留痕一条");
    }

    // ---------- 5. rename 接缝：动作可构造；字节改名本轮不落地 ----------

    private static void checkRenameSeam() {
        AwRewriteAction rename = AwRewriteAction.rename(
                AccessWidenerEntry.TargetType.METHOD, "com/example/Foo", "old", "()V", "new");
        TestSuite.recordCheck(rename.kind() == AwRewriteAction.Kind.RENAME_MEMBER,
                "rename 动作类型为 RENAME_MEMBER");
        TestSuite.recordCheck(rename.detail().contains("new"), "rename 动作携带目标新名");
        // 边界说明：单类内同名同步与跨类引用更新超出本轮范围，转换器对 rename 仅留痕、不动字节。
    }

    // ---------- 合成 class 与回读工具 ----------

    private static byte[] syntheticFooClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PROTECTED | Opcodes.ACC_FINAL, "com/example/Foo",
                null, "java/lang/Object", null);
        FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                "f", "Z", null, null);
        fv.visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                "m", "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] syntheticBarClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PROTECTED, "com/example/Bar",
                null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PRIVATE, "bar", "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static Flags readFlags(byte[] bytes) {
        Flags out = new Flags();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature,
                              String superName, String[] interfaces) {
                out.classAccess = access;
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor,
                                           String signature, Object value) {
                out.fields.put(name + descriptor, access);
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                out.methods.put(name + descriptor, access);
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }
        }, 0);
        return out;
    }

    private static void deleteRecursively(Path root) throws Exception {
        if (!Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                }
            });
        }
    }

    private static final class Flags {
        int classAccess;
        final Map<String, Integer> fields = new java.util.HashMap<>();
        final Map<String, Integer> methods = new java.util.HashMap<>();

        int fieldAccess(String name, String descriptor) {
            return fields.getOrDefault(name + descriptor, 0);
        }

        int methodAccess(String name, String descriptor) {
            return methods.getOrDefault(name + descriptor, 0);
        }
    }
}
