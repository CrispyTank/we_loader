package io.weloader.test.fixture;

/**
 * 实例方法引用夹具：公开无参构造 + 非静态工厂方法 {@code create()}。
 */
public final class DemoInstanceMethodHolder {

    /** 公开无参构造。 */
    public DemoInstanceMethodHolder() {
    }

    /**
     * 非静态工厂方法。
     *
     * @return 新实例
     */
    public DemoInstanceMethodHolder create() {
        return new DemoInstanceMethodHolder();
    }
}
