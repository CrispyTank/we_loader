package io.weloader.core.aw;

/**
 * 单条访问加宽（Access Widener）条目。
 *
 * <p>自研兼容模型：对应 Fabric/NeoForge {@code .accesswidener} 文件中的一行声明。
 * 真实成员访问符改写（public/protected/可扩展/可变）在类转换接缝落地，BLOCKED-on-real-MC。</p>
 *
 * @param accessor   访问器
 * @param type       目标类型
 * @param owner      目标类内部名（斜杠分隔）
 * @param memberName 成员名；类条目为 {@code null}
 * @param descriptor 成员描述符；类条目为 {@code null}
 */
public record AccessWidenerEntry(Accessor accessor, TargetType type, String owner,
                                 String memberName, String descriptor) {

    /** 访问器种类。 */
    public enum Accessor {
        /** 提升为可访问。 */
        ACCESSIBLE,
        /** 提升为可扩展（类可继承、成员可重写）。 */
        EXTENDABLE,
        /** 提升为可变（字段可写）。 */
        MUTABLE;

        /**
         * 按声明串解析访问器。
         *
         * @param token 声明串
         * @return 访问器
         * @throws IllegalArgumentException 未知访问器
         */
        public static Accessor from(String token) {
            return switch (token) {
                case "accessible" -> ACCESSIBLE;
                case "extendable" -> EXTENDABLE;
                case "mutable" -> MUTABLE;
                default -> throw new IllegalArgumentException("未知访问器: " + token);
            };
        }
    }

    /** 目标种类。 */
    public enum TargetType {
        /** 类。 */
        CLASS,
        /** 字段。 */
        FIELD,
        /** 方法。 */
        METHOD;

        /**
         * 按声明串解析目标种类。
         *
         * @param token 声明串
         * @return 目标种类
         * @throws IllegalArgumentException 未知种类
         */
        public static TargetType from(String token) {
            return switch (token) {
                case "class" -> CLASS;
                case "field" -> FIELD;
                case "method" -> METHOD;
                default -> throw new IllegalArgumentException("未知目标类型: " + token);
            };
        }
    }
}
