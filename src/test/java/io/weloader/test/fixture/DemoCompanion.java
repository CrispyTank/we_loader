package io.weloader.test.fixture;

/**
 * 模拟 Kotlin companion object：外层类静态 {@code Companion} 字段持有伴生对象实例。
 */
public final class DemoCompanion {

    public static final Companion Companion = new Companion();

    private DemoCompanion() {
    }

    /** 伴生对象类型。 */
    public static final class Companion {

        private Companion() {
        }
    }
}
