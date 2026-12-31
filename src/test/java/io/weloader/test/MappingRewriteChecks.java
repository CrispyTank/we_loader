package io.weloader.test;

import io.weloader.core.mapping.MappingRewriteTransformer;
import io.weloader.resolve.mapping.IntermediaryResolver;
import io.weloader.resolve.mapping.MappingRegistry;
import io.weloader.resolve.mapping.TinyMappings;
import io.weloader.resolve.mapping.TinyV2Parser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * B 轨「模组字节码常量池 intermediary → obf 重写」离线链路断言。
 *
 * <p>全部使用合成 tiny v2 夹具与 ASM 合成字节码：不加载真实 MC 类、不读取真实映射 blob、
 * 不联网。覆盖：superName / interfaces 换算、字段声明与字段指令（含同名字段按描述符隔离）、
 * 方法声明与方法调用指令、TYPE 指令、LDC 内部名字符串保守换算、未命中成员保留原名并留痕、
 * 空注册表直通、模组自有包名保留、非法字节安全降级。</p>
 *
 * <p>命名段边界：本 harness 只验证 intermediary ↔ obf 段；named ↔ obf 联接属 C 类缺口，
 * 不在本轮冒充已验。真实 MC 类兼容性 BLOCKED-on-real-MC。</p>
 */
public final class MappingRewriteChecks {

    private MappingRewriteChecks() {
    }

    private static final String C1 = "net/minecraft/class_1";
    private static final String C2 = "net/minecraft/class_2";

    /** 合成 tiny v2 夹具：official(obf) ↔ intermediary，含字段 / 方法与同名描述符隔离样本。 */
    private static final String FIXTURE_TINY = ""
            + "tiny 2 0 official intermediary\n"
            + "c aaa " + C1 + "\n"
            + "\tf Laaa; fieldA fieldB\n"
            + "\tf Laaa; dupField dupA\n"
            + "\tf I dupField dupB\n"
            + "\tm ()V methodA methodB\n"
            + "c bbb " + C2 + "\n"
            + "\tf Lbbb; fieldC fieldD\n"
            + "\tm ()I methodC methodD\n";

    public static void run() throws Exception {
        checkPopulatedRegistryRewrite();
        checkEmptyRegistryPassthrough();
        checkMalformedBytesSafe();
    }

    // ------------------------------------------------------------------
    // 1. 注入夹具映射：类 / 字段 / 方法 / 指令 / LDC 全触点换算与未命中留痕
    // ------------------------------------------------------------------

    private static void checkPopulatedRegistryRewrite() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));
            TestSuite.recordCheck(registry.isAvailable(), "夹具注入后注册表 isAvailable 为 true");

            byte[] original = syntheticProbeClass();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] rewritten = transformer.transform("com/example/Probe", original,
                    MappingRewriteChecks.class.getClassLoader());

            TestSuite.recordCheck(rewritten != null && rewritten.length > 0, "转换器返回非空字节");
            TestSuite.recordCheck(rewritten != original, "有改动时返回新字节数组（未原地修改输入）");

            Probe probe = readBack(rewritten);

            // 类声明触点：superName / interfaces
            TestSuite.recordCheck("aaa".equals(probe.superName),
                    "superName 由 " + C1 + " 翻译为 aaa，实际 " + probe.superName);
            TestSuite.recordCheck(probe.interfaces.contains("bbb"),
                    "interfaces 由 " + C2 + " 翻译为 bbb，实际 " + probe.interfaces);
            TestSuite.recordCheck("com/example/Probe".equals(probe.className),
                    "模组自有类名 com/example/Probe 保留，实际 " + probe.className);

            // 字段声明触点：模组自有类上声明的字段名保留，描述符内 MC 类名翻译
            TestSuite.recordCheck("Lbbb;".equals(probe.fields.get("fieldD")),
                    "声明字段 fieldD 描述符 → Lbbb;，实际 " + probe.fields);
            TestSuite.recordCheck("Laaa;".equals(probe.fields.get("fieldB")),
                    "声明字段 fieldB 描述符 → Laaa;，实际 " + probe.fields);
            TestSuite.recordCheck("Laaa;".equals(probe.fields.get("dupA")),
                    "声明字段 dupA 描述符 → Laaa;，实际 " + probe.fields);
            TestSuite.recordCheck("I".equals(probe.fields.get("dupB")),
                    "声明字段 dupB 描述符 → I，实际 " + probe.fields);

            // 方法调用指令：owner / 名 / 描述符换算
            Insn methodCall = findInsn(probe, "INSN_METHOD", "methodA");
            TestSuite.recordCheck(methodCall != null && "aaa".equals(methodCall.owner())
                            && "()V".equals(methodCall.desc()),
                    "方法指令 methodB/()V → aaa.methodA/()V，实际 " + methodCall);

            // 字段访问指令：owner / 名 / 描述符换算
            Insn fieldC = findInsn(probe, "INSN_FIELD", "fieldC");
            TestSuite.recordCheck(fieldC != null && "bbb".equals(fieldC.owner())
                            && "Lbbb;".equals(fieldC.desc()),
                    "字段指令 fieldD/L" + C2 + "; → bbb.fieldC/Lbbb;，实际 " + fieldC);
            // 同名 official 字段 dupField 按描述符隔离：对象型 Laaa; 与整型 I 各命中各自 intermediary 条目
            Insn dupObj = findInsn(probe, "INSN_FIELD", "dupField", "Laaa;");
            TestSuite.recordCheck(dupObj != null && "aaa".equals(dupObj.owner())
                            && "Laaa;".equals(dupObj.desc()),
                    "字段指令 dupA/Laaa; → aaa.dupField/Laaa;，实际 " + dupObj);
            Insn dupInt = findInsn(probe, "INSN_FIELD", "dupField", "I");
            TestSuite.recordCheck(dupInt != null && "aaa".equals(dupInt.owner())
                            && "I".equals(dupInt.desc()),
                    "字段指令 dupB/I → aaa.dupField/I，实际 " + dupInt);
            TestSuite.recordCheck(dupObj != null && dupInt != null
                            && !dupObj.desc().equals(dupInt.desc()),
                    "同名字段 dupField 按描述符隔离，未串条目");

            // 未命中成员：owner 类名照常翻译，成员名 / 描述符保留并留痕
            Insn missingField = findInsn(probe, "INSN_FIELD", "missingField");
            TestSuite.recordCheck(missingField != null && "aaa".equals(missingField.owner())
                            && "missingField".equals(missingField.name())
                            && "Laaa;".equals(missingField.desc()),
                    "未命中字段 missingField 保留原名，owner 翻译为 aaa，实际 " + missingField);
            Insn missingMethod = findInsn(probe, "INSN_METHOD", "missingMethod");
            TestSuite.recordCheck(missingMethod != null && "aaa".equals(missingMethod.owner())
                            && "missingMethod".equals(missingMethod.name())
                            && "()V".equals(missingMethod.desc()),
                    "未命中方法 missingMethod 保留原名，owner 翻译为 aaa，实际 " + missingMethod);

            // TYPE 指令（NEW）与 LDC 字符串
            TestSuite.recordCheck(probe.typeTargets.contains("aaa"),
                    "TYPE 指令 NEW " + C1 + " → aaa，实际 " + probe.typeTargets);
            TestSuite.recordCheck(probe.ldcValues.contains("aaa"),
                    "LDC 内部名 " + C1 + " → aaa，实际 " + probe.ldcValues);

            // 留痕断言：有命中改写，也有未命中保留记录
            List<MappingRewriteTransformer.MemberTrace> traces = transformer.getTraces();
            TestSuite.recordCheck(transformer.getRewrittenCount() > 0,
                    "存在命中 obf 名的改写留痕，改写条数 " + transformer.getRewrittenCount());
            TestSuite.recordCheck(traces.stream().anyMatch(t -> !t.rewritten()
                            && "missingField".equals(t.member())),
                    "未命中字段 missingField 已留痕（rewritten=false）");
            TestSuite.recordCheck(traces.stream().anyMatch(t -> !t.rewritten()
                            && "missingMethod".equals(t.member())),
                    "未命中方法 missingMethod 已留痕（rewritten=false）");
            TestSuite.recordCheck(transformer.getTraceCount() == traces.size(),
                    "留痕 getter 计数与列表一致");

            // MC 归属类（自身即 intermediary 命名）声明字段 / 方法：成员名命中 obf 名
            byte[] mcOwned = syntheticMcOwnedClass();
            byte[] mcOut = transformer.transform(C1, mcOwned,
                    MappingRewriteChecks.class.getClassLoader());
            Probe mcProbe = readBack(mcOut);
            TestSuite.recordCheck("Laaa;".equals(mcProbe.fields.get("fieldA")),
                    "MC 归属类声明字段 fieldB/L" + C1 + "; → fieldA/Laaa;，实际 " + mcProbe.fields);
            TestSuite.recordCheck("()V".equals(mcProbe.methods.get("methodA")),
                    "MC 归属类声明方法 methodB/()V → methodA/()V，实际 " + mcProbe.methods);
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 2. 空注册表：字节直通（同一数组引用），不产生改写
    // ------------------------------------------------------------------

    private static void checkEmptyRegistryPassthrough() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyMappings.empty());
            TestSuite.recordCheck(!registry.isAvailable(), "空注册表探针 isAvailable 为 false");

            byte[] original = syntheticProbeClass();
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform("com/example/Probe", original,
                    MappingRewriteChecks.class.getClassLoader());

            TestSuite.recordCheck(out == original, "空注册表直通返回原字节数组引用");
            TestSuite.recordCheck(java.util.Arrays.equals(original, out), "空注册表字节内容不变");
            TestSuite.recordCheck(transformer.getTraceCount() == 0, "空注册表不产生留痕");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 3. 非法字节：ASM 读取失败安全降级，返回原字节，不抛裸异常
    // ------------------------------------------------------------------

    private static void checkMalformedBytesSafe() {
        MappingRegistry registry = MappingRegistry.getInstance();
        IntermediaryResolver previous = registry.replaceResolver(
                new IntermediaryResolver(TinyMappings.empty()));
        try {
            registry.setMappings(TinyV2Parser.parse(FIXTURE_TINY));
            byte[] garbage = new byte[]{1, 2, 3, 4, 5};
            MappingRewriteTransformer transformer = new MappingRewriteTransformer(registry);
            byte[] out = transformer.transform("com/example/Bad", garbage,
                    MappingRewriteChecks.class.getClassLoader());
            TestSuite.recordCheck(out == garbage, "非法字节安全降级返回原字节，未抛裸异常");
        } finally {
            registry.replaceResolver(previous);
        }
    }

    // ------------------------------------------------------------------
    // 合成字节码与回读
    // ------------------------------------------------------------------

    /** 合成探针类：super=C1，实现 C2，含隔离字段样本与覆盖各指令触点的方法体。 */
    private static byte[] syntheticProbeClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "com/example/Probe", null, C1,
                new String[]{C2});

        // 字段：fieldD: C2；fieldB: C1；dupB: I；dupA: C1（同名描述符隔离样本）
        addField(cw, "fieldD", "L" + C2 + ";");
        addField(cw, "fieldB", "L" + C1 + ";");
        addField(cw, "dupB", "I");
        addField(cw, "dupA", "L" + C1 + ";");

        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "probe", "()V", null, null);
        mv.visitCode();

        // NEW C1 / DUP / INVOKESPECIAL <init> / POP
        mv.visitTypeInsn(Opcodes.NEW, C1);
        mv.visitInsn(Opcodes.DUP);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, C1, "<init>", "()V", false);
        mv.visitInsn(Opcodes.POP);

        // INVOKEVIRTUAL C1.methodB ()V
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, C1, "methodB", "()V", false);

        // GETFIELD C2.fieldD : L C2;
        mv.visitFieldInsn(Opcodes.GETFIELD, C2, "fieldD", "L" + C2 + ";");
        mv.visitInsn(Opcodes.POP);

        // GETFIELD C1.dupA : L C1;（描述符隔离样本：对象型）
        mv.visitFieldInsn(Opcodes.GETFIELD, C1, "dupA", "L" + C1 + ";");
        mv.visitInsn(Opcodes.POP);

        // GETFIELD C1.dupB : I（描述符隔离样本：整型）
        mv.visitFieldInsn(Opcodes.GETFIELD, C1, "dupB", "I");
        mv.visitInsn(Opcodes.POP);

        // GETFIELD C1.missingField : L C1;（未命中样本）
        mv.visitFieldInsn(Opcodes.GETFIELD, C1, "missingField", "L" + C1 + ";");
        mv.visitInsn(Opcodes.POP);

        // INVOKEVIRTUAL C1.missingMethod ()V（未命中样本）
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, C1, "missingMethod", "()V", false);

        // LDC C1 字符串（内部名保守换算样本）
        mv.visitLdcInsn(C1);
        mv.visitInsn(Opcodes.POP);

        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** 合成自身即 intermediary 命名的 MC 归属类样本：声明字段 fieldB 与方法 methodB。 */
    private static byte[] syntheticMcOwnedClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, C1, null, "java/lang/Object", null);
        addField(cw, "fieldB", "L" + C1 + ";");
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "methodB", "()V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static void addField(ClassWriter cw, String name, String descriptor) {
        FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE, name, descriptor, null, null);
        fv.visitEnd();
    }

    /** 回读快照：类名 / superName / interfaces / 字段表 / 指令触点。 */
    private static final class Probe {
        private String className;
        private String superName;
        private final List<String> interfaces = new ArrayList<>();
        private final Map<String, String> fields = new LinkedHashMap<>();
        private final Map<String, String> methods = new LinkedHashMap<>();
        private final List<Insn> insns = new ArrayList<>();
        private final List<String> typeTargets = new ArrayList<>();
        private final List<String> ldcValues = new ArrayList<>();
    }

    /** 指令快照记录。 */
    private record Insn(String kind, String owner, String name, String desc,
                        String typeTarget, String ldc) {
    }

    private static Probe readBack(byte[] bytes) {
        Probe probe = new Probe();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature,
                              String superName, String[] interfaces) {
                probe.className = name;
                probe.superName = superName;
                if (interfaces != null) {
                    java.util.Collections.addAll(probe.interfaces, interfaces);
                }
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor,
                                           String signature, Object value) {
                probe.fields.put(name, descriptor);
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                probe.methods.put(name, descriptor);
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        probe.typeTargets.add(type);
                        probe.insns.add(new Insn("TYPE", null, null, null, type, null));
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String member,
                                               String descriptor) {
                        probe.insns.add(new Insn("INSN_FIELD", owner, member, descriptor, null, null));
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String member,
                                                String descriptor, boolean isInterface) {
                        probe.insns.add(new Insn("INSN_METHOD", owner, member, descriptor, null, null));
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        if (value instanceof String s) {
                            probe.ldcValues.add(s);
                        }
                    }
                };
            }
        }, 0);
        return probe;
    }

    private static Insn findInsn(Probe probe, String kind, String member) {
        return findInsn(probe, kind, member, null);
    }

    private static Insn findInsn(Probe probe, String kind, String member, String desc) {
        for (Insn insn : probe.insns) {
            if (kind.equals(insn.kind()) && member.equals(insn.name())
                    && (desc == null || desc.equals(insn.desc()))) {
                return insn;
            }
        }
        return null;
    }
}
