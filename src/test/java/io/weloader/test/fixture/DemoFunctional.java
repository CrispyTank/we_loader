package io.weloader.test.fixture;

/**
 * 函数式接口夹具：用于验证方法引用句柄代理。
 */
@FunctionalInterface
public interface DemoFunctional {

    /**
     * @return 回调结果
     */
    String run();
}
