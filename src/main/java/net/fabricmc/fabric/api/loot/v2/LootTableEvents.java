package net.fabricmc.fabric.api.loot.v2;

import io.weloader.core.compat.event.FabricEventRegistry;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.util.Identifier;
import net.fabricmc.fabric.api.util.TriState;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.Function;
import java.util.function.BiFunction;

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.loot.v2.LootTableEvents。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public class LootTableEvents {
    public static final Event<Object> REPLACE = FabricEventRegistry.create("LootTableEvents.REPLACE");
    public static final Event<Object> MODIFY = FabricEventRegistry.create("LootTableEvents.MODIFY");
    public static final Event<Object> ALL_LOADED = FabricEventRegistry.create("LootTableEvents.ALL_LOADED");
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Replace {
        Object replaceLootTable(Object resourceManager, Object lootManager, Identifier id, Object original, Object source);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Modify {
        void modifyLootTable(Object resourceManager, Object lootManager, Identifier id, Object tableBuilder, Object source);
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public interface Loaded {
        void onLootTablesLoaded(Object resourceManager, Object lootManager);
    }
}
