package com.terraformersmc.modmenu.api;

import java.util.Collections;
import java.util.Map;
import java.util.function.Consumer;

/**
 * ModMenu 模组 API 入口（自研兼容门面，独立编写，不复制上游源码）。
 *
 * <p>镜像上游 ModMenu API（分支 1.20.1）{@code com.terraformersmc.modmenu.api.ModMenuApi}：
 * 模组在 {@code fabric.mod.json} 的 {@code entrypoints.modmenu} 段登记一个实现本接口的类，
 * ModMenu 据此读取配置界面工厂、提供表与模组包徽标（badge）。</p>
 *
 * <p>边界口径：本门面只固定接口签名与默认方法接缝；真实 ModMenu 菜单集成、界面弹出、
 * {@code ModsScreen}/{@code Text} 求值绑定 ModMenu/MC 运行时，离线无头环境不可验，标
 * {@code BLOCKED-on-real-MC}。MC/ModMenu 运行时类型在本层一律以 {@code Object} 占位。</p>
 */
public interface ModMenuApi {

    /**
     * 构造 Mods 列表界面。
     *
     * <p>上游静态方法：{@code static Screen createModsScreen(Screen previous)}，
     * 实现为 {@code new ModsScreen(previous)}。离线无 {@code ModsScreen} 类型，本接缝返回
     * {@code null}，真实界面构造 BLOCKED-on-real-MC。</p>
     *
     * @param previous 父界面（上游 Screen；本层 Object 占位）
     * @return {@code null} 占位；真实 Mods 界面绑定 MC 运行时
     */
    static Object createModsScreen(Object previous) {
        // BLOCKED-on-real-MC：离线无 net.minecraft.client.gui.screen.Screen / ModsScreen 类型。
        return null;
    }

    /**
     * 取得 Mods 按钮文案。
     *
     * <p>上游静态方法：{@code static Text createModsButtonText()}，返回
     * {@code ModMenu.createModsButtonText(true)}。离线无 {@code Text} 类型，本接缝返回
     * {@code null}，真实文案求值 BLOCKED-on-real-MC。</p>
     *
     * @return {@code null} 占位；真实 Text 绑定 MC 运行时
     */
    static Object createModsButtonText() {
        // BLOCKED-on-real-MC：离线无 net.minecraft.text.Text 类型。
        return null;
    }

    /**
     * 提供本模组的配置界面工厂；默认空工厂（无配置界面，工厂 {@code create} 返回 {@code null}）。
     *
     * @return 配置界面工厂（非 null）
     */
    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> null;
    }

    /**
     * 提供按模组 id 索引的额外配置界面工厂表（供其他模组配置入口聚合）。
     *
     * <p>上游默认实现返回 {@code ImmutableMap.of()}；本层不依赖 guava 运行时，返回
     * {@link Collections#emptyMap()} 的不可变空表。</p>
     *
     * @return 模组 id → 配置界面工厂；不可变空表
     */
    default Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return Collections.emptyMap();
    }

    /**
     * 回调附加模组包徽标（badge）。
     *
     * <p>上游默认实现为 no-op；模组实现可向传入的消费者 {@link Consumer} 提供徽标标识。
     * 本层默认空实现，不抛异常。</p>
     *
     * @param consumer 徽标标识消费者（上游 {@code Consumer<String>}）
     */
    default void attachModpackBadges(Consumer<String> consumer) {
        // no-op：上游默认空实现。
    }
}
