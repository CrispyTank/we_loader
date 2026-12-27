package net.fabricmc.fabric.api.util;

/**
 * NBT 类型码常量门面。对应上游 {@code net.fabricmc.fabric.api.util.NbtType}。
 *
 * @deprecated 上游已将该类型标记为弃用，本层仅保留常量壳以兼容旧模组引用。
 */
@Deprecated
public final class NbtType {
    /** END。 */
    public static final int END = 0;
    /** BYTE。 */
    public static final int BYTE = 1;
    /** SHORT。 */
    public static final int SHORT = 2;
    /** INT。 */
    public static final int INT = 3;
    /** LONG。 */
    public static final int LONG = 4;
    /** FLOAT。 */
    public static final int FLOAT = 5;
    /** DOUBLE。 */
    public static final int DOUBLE = 6;
    /** BYTE_ARRAY。 */
    public static final int BYTE_ARRAY = 7;
    /** STRING。 */
    public static final int STRING = 8;
    /** LIST。 */
    public static final int LIST = 9;
    /** COMPOUND。 */
    public static final int COMPOUND = 10;
    /** INT_ARRAY。 */
    public static final int INT_ARRAY = 11;
    /** LONG_ARRAY。 */
    public static final int LONG_ARRAY = 12;
    /** NUMBER 聚合类型。 */
    public static final int NUMBER = 99;

    private NbtType() {
    }
}
