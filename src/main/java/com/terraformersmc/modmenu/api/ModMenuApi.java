package com.terraformersmc.modmenu.api;

/**
 * ModMenu 模组 API 入口（自研兼容门面）。
 *
 * <p>对应上游 ModMenu API {@code com.terraformersmc.modmenu.api.ModMenuApi}：模组在
 * {@code fabric.mod.json} 的 {@code entrypoints.modmenu} 段登记一个实现本接口的类，
 * ModMenu 据此读取配置界面工厂与配置项标识。</p>
 *
 * <p>边界口径：本门面只固定接口签名与默认方法接缝；真实 ModMenu 菜单集成、界面弹出与
 * 配置项解析绑定 ModMenu 运行时，无头环境不可验，标 {@code BLOCKED-on-real-MC}。</p>
 */
public interface ModMenuApi {

    /**
     * 提供模组配置界面工厂；默认空工厂（无配置界面）。
     *
     * @return 配置界面工厂
     */
    default ModConfigScreenFactory<?> getModConfigScreenFactory() {
        return ModConfigScreenFactory.empty();
    }

    /**
     * 配置项标识（用于在配置界面内定位本模组条目）；默认空串。
     *
     * @return 配置项标识
     */
    default String getConfigId() {
        return "";
    }
}
