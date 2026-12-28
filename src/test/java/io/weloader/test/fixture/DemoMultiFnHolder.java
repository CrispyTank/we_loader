package io.weloader.test.fixture;

/**
 * 多参函数式接口代理夹具：静态双参方法 + 签名不符负例方法。
 */
public final class DemoMultiFnHolder {

    private DemoMultiFnHolder() {
    }

    /**
     * 与 {@link DemoBiFunction} 签名匹配的静态双参方法。
     *
     * @param first  第一个参数
     * @param second 第二个参数
     * @return 拼接结果
     */
    public static String join(String first, String second) {
        return first + "-" + second;
    }

    /**
     * 签名不符：参数数量不同（单参）。
     *
     * @param first 参数
     * @return 固定串
     */
    public static String single(String first) {
        return first;
    }

    /**
     * 签名不符：第二个参数类型不可赋值给 String。
     *
     * @param first 第一个参数
     * @param second 整型参数
     * @return 固定串
     */
    public static String numeric(String first, int second) {
        return first + second;
    }
}
