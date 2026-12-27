package io.weloader.test.fixture;

/**
 * 静态字段引用目标：静态字段 {@code instance} 持有可赋值实例。
 */
public final class DemoFieldHolder {

    public static final DemoFieldHolder instance = new DemoFieldHolder();

    private DemoFieldHolder() {
    }
}
