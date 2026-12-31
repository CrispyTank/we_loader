package io.weloader.core.aw;

import io.weloader.test.TestSuite;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * AW 成员改名离线校验：声明改名、同类内 FIELD/METHOD 指令引用同步改名、跨类引用保持原名。
 * 合成字节码经 ASM 回读断言；跨类引用更新、桥接/lambda 内部类、注解成员值仍属 C 类缺口，
 * 真实 MC 类改写为 BLOCKED-on-real-MC，不在本 harness 冒充已验。
 */
public final class AwRenameChecks {

    private AwRenameChecks() {
    }

    public static void run() {
        checkSameClassRename();
        checkCrossClassReferenceUntouched();
    }

    /** 声明改名 + 同类内引用同步改名。 */
    private static void checkSameClassRename() {
        byte[] original = syntheticRenClass();
        List<AwRewriteAction> actions = List.of(
                AwRewriteAction.rename(AccessWidenerEntry.TargetType.FIELD,
                        "com/example/Ren", "oldField", "I", "newField"),
                AwRewriteAction.rename(AccessWidenerEntry.TargetType.METHOD,
                        "com/example/Ren", "oldMethod", "()V", "newMethod"));

        byte[] rewritten = AwAccessRewriter.apply(original, actions);
        ReadBack back = readBack(rewritten);

        TestSuite.recordCheck(back.fieldDeclarations.contains("newField:I"),
                "字段声明已改名为 newField（回读）");
        TestSuite.recordCheck(!back.fieldDeclarations.contains("oldField:I"),
                "原字段声明 oldField 已不存在（回读）");
        TestSuite.recordCheck(back.methodDeclarations.contains("newMethod:()V"),
                "方法声明已改名为 newMethod（回读）");
        TestSuite.recordCheck(!back.methodDeclarations.contains("oldMethod:()V"),
                "原方法声明 oldMethod 已不存在（回读）");

        boolean selfFieldRenamed = back.fieldInsns.stream()
                .anyMatch(i -> Objects.equals(i.owner, "com/example/Ren")
                        && Objects.equals(i.name, "newField"));
        boolean selfFieldOldRemains = back.fieldInsns.stream()
                .anyMatch(i -> Objects.equals(i.owner, "com/example/Ren")
                        && Objects.equals(i.name, "oldField"));
        TestSuite.recordCheck(selfFieldRenamed, "同类内字段引用同步改为 newField（回读）");
        TestSuite.recordCheck(!selfFieldOldRemains, "同类内旧字段引用已不存在（回读）");

        boolean selfMethodRenamed = back.methodInsns.stream()
                .anyMatch(i -> Objects.equals(i.owner, "com/example/Ren")
                        && Objects.equals(i.name, "newMethod"));
        boolean selfMethodOldRemains = back.methodInsns.stream()
                .anyMatch(i -> Objects.equals(i.owner, "com/example/Ren")
                        && Objects.equals(i.name, "oldMethod"));
        TestSuite.recordCheck(selfMethodRenamed, "同类内方法引用同步改为 newMethod（回读）");
        TestSuite.recordCheck(!selfMethodOldRemains, "同类内旧方法引用已不存在（回读）");
    }

    /** 跨类引用：owner 为别的类时保持原名，本轮不做跨类重写。 */
    private static void checkCrossClassReferenceUntouched() {
        byte[] original = syntheticRenClass();
        List<AwRewriteAction> actions = List.of(
                AwRewriteAction.rename(AccessWidenerEntry.TargetType.FIELD,
                        "com/example/Ren", "oldField", "I", "newField"));
        byte[] rewritten = AwAccessRewriter.apply(original, actions);
        ReadBack back = readBack(rewritten);

        boolean crossClassKept = back.fieldInsns.stream()
                .anyMatch(i -> Objects.equals(i.owner, "com/example/Other")
                        && Objects.equals(i.name, "otherField"));
        TestSuite.recordCheck(crossClassKept,
                "跨类字段引用保持原名 otherField（跨类重写本轮不落地，回读）");
    }

    // ---------- 合成字节码与回读 ----------

    private static byte[] syntheticRenClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "com/example/Ren", null,
                "java/lang/Object", null);

        FieldVisitor fv = cw.visitField(Opcodes.ACC_PRIVATE, "oldField", "I", null, null);
        fv.visitEnd();

        MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(1, 1);
        ctor.visitEnd();

        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "oldMethod", "()V", null, null);
        mv.visitCode();
        // 同类字段读
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETFIELD, "com/example/Ren", "oldField", "I");
        mv.visitInsn(Opcodes.POP);
        // 同类方法自调用
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "com/example/Ren", "oldMethod", "()V", false);
        // 跨类静态字段读（owner 为别的类）
        mv.visitFieldInsn(Opcodes.GETSTATIC, "com/example/Other", "otherField", "I");
        mv.visitInsn(Opcodes.POP);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(2, 1);
        mv.visitEnd();

        cw.visitEnd();
        return cw.toByteArray();
    }

    private static ReadBack readBack(byte[] bytes) {
        ReadBack out = new ReadBack();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public FieldVisitor visitField(int access, String name, String descriptor,
                                           String signature, Object value) {
                out.fieldDeclarations.add(name + ":" + descriptor);
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                out.methodDeclarations.add(name + ":" + descriptor);
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name,
                        descriptor, signature, exceptions)) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name,
                                               String descriptor) {
                        out.fieldInsns.add(new InsnRef(owner, name, descriptor));
                        super.visitFieldInsn(opcode, owner, name, descriptor);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name,
                                                String descriptor, boolean isInterface) {
                        out.methodInsns.add(new InsnRef(owner, name, descriptor));
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }
                };
            }
        }, 0);
        return out;
    }

    private static final class InsnRef {
        final String owner;
        final String name;
        final String descriptor;

        InsnRef(String owner, String name, String descriptor) {
            this.owner = owner;
            this.name = name;
            this.descriptor = descriptor;
        }
    }

    private static final class ReadBack {
        final List<String> fieldDeclarations = new ArrayList<>();
        final List<String> methodDeclarations = new ArrayList<>();
        final List<InsnRef> fieldInsns = new ArrayList<>();
        final List<InsnRef> methodInsns = new ArrayList<>();
    }
}
