package io.weloader.test.fixture;

/**
 * companion 对象成员引用夹具：外层静态 {@code Companion} 持有一个实例方法。
 */
public final class DemoCompanionMember {

    /** 伴生对象实例。 */
    public static final Companion Companion = new Companion();

    private DemoCompanionMember() {
    }

    /** 伴生对象类型。 */
    public static final class Companion {

        private Companion() {
        }

        /**
         * 伴生对象实例方法。
         *
         * @return 固定标记串
         */
        public String value() {
            return "companion-member";
        }
    }
}
