package io.weloader.test.fixture;

/**
 * 同名字段与方法歧义夹具：同时存在静态字段 {@code foo} 与静态方法 {@code foo()}。
 */
public final class DemoAmbiguity {

    /** 同名静态字段。 */
    public static final String foo = "field";

    private DemoAmbiguity() {
    }

    /** 同名静态方法。 */
    public static String foo() {
        return "method";
    }
}
