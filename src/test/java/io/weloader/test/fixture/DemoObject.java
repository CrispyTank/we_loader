package io.weloader.test.fixture;

/**
 * 模拟 Kotlin `object` 单例：私有构造 + 静态 INSTANCE 字段。
 */
public final class DemoObject {

    public static final DemoObject INSTANCE = new DemoObject();

    private DemoObject() {
    }
}
