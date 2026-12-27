package net.fabricmc.fabric.api.transfer.v1.item;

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

/** B2 兼容门面，对应上游 net.fabricmc.fabric.api.transfer.v1.item.PlayerInventoryStorage。BLOCKED-on-real-MC：绑定 MC 运行时的回调/求值在无头环境未验证；方法签名骨架自研，MC 对象以 Object/泛型占位。 */
public interface PlayerInventoryStorage {
    long insert(Object resource, long maxAmount, Object transaction);
    long offer(Object variant, long maxAmount, Object transaction);
    void drop(Object variant, long amount, boolean throwRandomly, boolean retainOwnership, Object transaction);
    Object getHandSlot(Object hand);
}
