package io.weloader.test.fixture;

/**
 * 双参函数式接口夹具：验证多参方法引用代理。
 */
@FunctionalInterface
public interface DemoBiFunction {

    /**
     * @param first  第一个参数
     * @param second 第二个参数
     * @return 回调结果
     */
    String apply(String first, String second);
}
