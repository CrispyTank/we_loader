package io.weloader.test.fixture;

/**
 * 函数式接口代理夹具：静态无参方法返回字符串。
 */
public final class DemoFnHolder {

    private DemoFnHolder() {
    }

    /**
     * @return 固定标记串
     */
    public static String handler() {
        return "proxy-ok";
    }
}
