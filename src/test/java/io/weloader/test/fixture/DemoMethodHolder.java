package io.weloader.test.fixture;

/**
 * 静态方法引用目标：无参静态工厂方法返回入口实例。
 */
public final class DemoMethodHolder {

    /**
     * @return 工厂创建的实例
     */
    public static DemoMethodHolder factory() {
        return new DemoMethodHolder();
    }

    private DemoMethodHolder() {
    }
}
