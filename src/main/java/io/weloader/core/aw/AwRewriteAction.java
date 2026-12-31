package io.weloader.core.aw;

/**
 * 访问加宽条目对应的字节码改写动作（接缝层，不直接读写 class 字节）。
 *
 * <p>自研兼容模型：把解析出的 {@link AccessWidenerEntry} 归并为三类改写动作，供类转换管线
 * 在真实 MC 类上挂载 ASM 访问符/改名改写点。当前无头环境不执行真实 MC 类字节码改写（
 * {@code BLOCKED-on-real-MC}），动作对象仅作为改写意图的结构化记录与探针留痕依据。</p>
 *
 * <ul>
 *   <li>{@link Kind#ADD_ACCESS}：提升可见性（accessible → 类/成员对外可访问）；</li>
 *   <li>{@link Kind#REMOVE_RESTRICTION}：剥离访问限制（extendable 去 final 允许继承/重写，
 *       mutable 去 final 允许字段写入）；</li>
 *   <li>{@link Kind#RENAME_MEMBER}：成员改名动作；{@code newName} 为机器可读的目标名，
 *       描述符保持不变。</li>
 * </ul>
 *
 * @param kind       动作种类
 * @param target     目标种类（类/字段/方法）
 * @param owner      目标类内部名（斜杠分隔）
 * @param memberName 成员原名；类动作为 {@code null}
 * @param descriptor 成员描述符；类动作为 {@code null}
 * @param detail     可读改写意图说明（探针/排障用）
 * @param newName    改名目标名（仅 RENAME_MEMBER；其余为 {@code null}）
 */
public record AwRewriteAction(Kind kind, AccessWidenerEntry.TargetType target, String owner,
                              String memberName, String descriptor, String detail, String newName) {

    /** 改写动作种类。 */
    public enum Kind {
        /** 提升可见性：把类/成员访问符放宽到可访问。 */
        ADD_ACCESS,
        /** 剥离限制：去 final / 去私有继承限制。 */
        REMOVE_RESTRICTION,
        /** 成员改名。 */
        RENAME_MEMBER
    }

    /**
     * 由解析条目归并改写动作。
     *
     * @param entry 解析条目；null 返回 null
     * @return 对应改写动作
     */
    public static AwRewriteAction fromEntry(AccessWidenerEntry entry) {
        if (entry == null) {
            return null;
        }
        AccessWidenerEntry.Accessor accessor = entry.accessor();
        Kind kind = switch (accessor) {
            case ACCESSIBLE -> Kind.ADD_ACCESS;
            case EXTENDABLE, MUTABLE -> Kind.REMOVE_RESTRICTION;
        };
        String detail = switch (accessor) {
            case ACCESSIBLE -> "放宽可见性为可访问";
            case EXTENDABLE -> "剥离 final/继承限制，允许继承与重写";
            case MUTABLE -> "剥离字段 final 限制，允许写入";
        };
        return new AwRewriteAction(kind, entry.type(), entry.owner(), entry.memberName(),
                entry.descriptor(), detail, null);
    }

    /**
     * 构造成员改名动作。
     *
     * @param target     目标种类（字段/方法）
     * @param owner      目标类内部名
     * @param memberName 成员原名
     * @param descriptor 成员描述符
     * @param newName    目标成员名
     * @return 改名动作
     */
    public static AwRewriteAction rename(AccessWidenerEntry.TargetType target, String owner,
                                         String memberName, String descriptor, String newName) {
        return new AwRewriteAction(Kind.RENAME_MEMBER, target, owner, memberName, descriptor,
                "成员改名为: " + newName, newName);
    }
}
