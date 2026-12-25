package io.weloader.mod;

import java.util.Arrays;
import java.util.List;

/**
 * 模组生命周期固定阶段，顺序不可调整。
 */
public enum LoadStage {

    /** 构造阶段：实例化模组对象、绑定入口。 */
    CONSTRUCT,

    /** 预初始化：早期资源准备。 */
    PRE_INIT,

    /** 初始化：模组主逻辑初始化。 */
    INIT,

    /** 后初始化：跨模组协作收尾。 */
    POST_INIT,

    /** 就绪：加载器完成，游戏可进入。 */
    READY;

    /**
     * 按固定顺序返回全部阶段。
     *
     * @return 阶段列表
     */
    public static List<LoadStage> ordered() {
        return Arrays.asList(values());
    }
}
