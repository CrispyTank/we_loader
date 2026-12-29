package io.weloader.resolve;

import java.util.Map;
import java.util.Set;

/**
 * Fabric API 提供面登记表：把我方自研门面（{@code net/fabricmc/fabric/api/**}）中
 * 实际存在的包，对应到上游 Fabric API 模块 id，供依赖解析阶段判定「该依赖由加载器门面层提供」。
 *
 * <p>口径边界：</p>
 * <ul>
 *   <li>登记表只收录我方源码树中确实存在对应门面包的模块 id；取不到对应包的模块 id 不登记、不硬塞；</li>
 *   <li>门面是 API 签名层（接口/记录/枚举/事件壳），方法体多为委托占位或空实现，<b>不代表与上游
 *       Fabric API 模块功能等价</b>，也不代表其完整运行时已落地；</li>
 *   <li>版本谓词按 {@link #FACADE_API_VERSION} 这一我方名义门面版本判定，属名义对齐，
 *       不据此声称满足上游 0.92.x 的功能要求。</li>
 * </ul>
 */
public final class FabricApiRegistry {

    /**
     * 我方门面 API 的名义版本号。仅用于解析阶段对提供面依赖做版本谓词判定；
     * 与上游 Fabric API 发布版本号无对应关系，不构成功能等价声明。
     */
    public static final String FACADE_API_VERSION = "2.5.0";

    /**
     * 运行环境内置提供（不在 mods 目录以模组形式出现）：Minecraft 本体、Fabric Loader 本体、
     * Fabric Language Kotlin 运行时、JVM 运行环境。
     */
    private static final Set<String> RUNTIME_PROVIDED = Set.of(
            "minecraft", "fabricloader", "fabric-language-kotlin", "java");

    /** Fabric API 元模块：模组整体依赖 {@code fabric-api} 视为门面层已提供。 */
    private static final Set<String> META_MODULES = Set.of("fabric-api");

    /**
     * 上游 Fabric API 模块 id → 我方实际存在的门面包路径（相对 {@code net/fabricmc/fabric/api/}）。
     * 每个条目均对应源码树中至少一个门面类；包路径可追溯。
     */
    private static final Map<String, String> MODULE_PACKAGE = Map.ofEntries(
            Map.entry("fabric-data-attachment-api-v1", "attachment/v1"),
            Map.entry("fabric-rendering-data-attachment-v1", "rendering/data/v1"),
            Map.entry("fabric-rendering-fluids-v1", "client/render/fluid/v1"),
            Map.entry("fabric-api-lookup-api-v1", "lookup/v1"),
            Map.entry("fabric-biome-api-v1", "biome/v1"),
            Map.entry("fabric-block-api-v1", "block/v1"),
            Map.entry("fabric-block-view-api-v2", "blockview/v2"),
            Map.entry("fabric-blockrenderlayer-v1", "blockrenderlayer/v1"),
            Map.entry("fabric-client-tags-api-v1", "tag/client/v1"),
            Map.entry("fabric-command-api-v1", "command/v1"),
            Map.entry("fabric-command-api-v2", "command/v2"),
            Map.entry("fabric-convention-tags-v1", "tag/convention/v1"),
            Map.entry("fabric-data-generation-api-v1", "datagen/v1"),
            Map.entry("fabric-dimensions-v1", "dimension/v1"),
            Map.entry("fabric-entity-events-v1", "entity/event/v1"),
            Map.entry("fabric-game-rule-api-v1", "gamerule/v1"),
            Map.entry("fabric-gametest-api-v1", "gametest/v1"),
            Map.entry("fabric-item-api-v1", "item/v1"),
            Map.entry("fabric-item-group-api-v1", "itemgroup/v1"),
            Map.entry("fabric-key-binding-api-v1", "client/keybinding/v1"),
            Map.entry("fabric-lifecycle-events-v1", "event/lifecycle/v1"),
            Map.entry("fabric-loot-api-v2", "loot/v2"),
            Map.entry("fabric-message-api-v1", "message/v1"),
            Map.entry("fabric-mining-level-api-v1", "mininglevel/v1"),
            Map.entry("fabric-model-loading-api-v1", "client/model/loading/v1"),
            Map.entry("fabric-networking-api-v1", "networking/v1"),
            Map.entry("fabric-object-builder-api-v1", "object/builder/v1"),
            Map.entry("fabric-particles-v1", "particle/v1"),
            Map.entry("fabric-recipe-api-v1", "recipe/v1"),
            Map.entry("fabric-renderer-api-v1", "renderer/v1"),
            Map.entry("fabric-rendering-v1", "client/rendering/v1"),
            Map.entry("fabric-resource-conditions-api-v1", "resource/conditions/v1"),
            Map.entry("fabric-screen-api-v1", "client/screen/v1"),
            Map.entry("fabric-screen-handler-api-v1", "screenhandler/v1"),
            Map.entry("fabric-sound-api-v1", "client/sound/v1"),
            Map.entry("fabric-transfer-api-v1", "transfer/v1"));

    private FabricApiRegistry() {
    }

    /**
     * 判断依赖 id 是否由加载器内置提供（运行环境 + Fabric API 元模块 + 已登记门面模块）。
     *
     * @param id 依赖模组/模块 id
     * @return 视为已提供返回 true
     */
    public static boolean isProvided(String id) {
        return id != null && (RUNTIME_PROVIDED.contains(id)
                || META_MODULES.contains(id)
                || MODULE_PACKAGE.containsKey(id));
    }

    /**
     * 是否为运行环境内置提供（MC 本体 / Loader / FLK / JVM），非 Fabric API 门面模块。
     *
     * @param id 依赖 id
     * @return 运行环境提供返回 true
     */
    public static boolean isRuntimeProvided(String id) {
        return id != null && RUNTIME_PROVIDED.contains(id);
    }

    /**
     * 是否为 Fabric API 元模块（如 {@code fabric-api}）。
     *
     * @param id 依赖 id
     * @return 元模块返回 true
     */
    public static boolean isMetaModule(String id) {
        return id != null && META_MODULES.contains(id);
    }

    /**
     * 返回模块 id 对应的门面包路径（相对 {@code net/fabricmc/fabric/api/}）。
     *
     * @param id Fabric API 模块 id
     * @return 门面包路径；未登记返回 {@code null}
     */
    public static String facadePackage(String id) {
        return id == null ? null : MODULE_PACKAGE.get(id);
    }

    /**
     * 已登记门面模块 id 集合（不可变视图）。
     *
     * @return 模块 id 集合
     */
    public static Set<String> moduleIds() {
        return MODULE_PACKAGE.keySet();
    }
}
