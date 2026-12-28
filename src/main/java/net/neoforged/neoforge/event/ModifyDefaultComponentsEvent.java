package net.neoforged.neoforge.event;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.IModBusEvent;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * B2 NeoForge 模组总线事件门面，对应上游
 * {@code net.neoforged.neoforge.event.ModifyDefaultComponentsEvent}。
 *
 * <p>用于修改物品默认数据组件；事件继承 {@link Event} 并实现 {@link IModBusEvent}
 * （仅可在模组私有总线派发）；<b>不可取消</b>。</p>
 *
 * <p>BLOCKED-on-real-MC：物品 / 数据组件补丁 / 注册表均绑定真实 MC 运行时，无头 harness
 * 不可触发；物品与补丁构建器以 {@code Object} / {@code Consumer} 占位，访问器返回安全默认值，
 * 签名骨架自研，未落地 MC 类型。</p>
 */
public final class ModifyDefaultComponentsEvent extends Event implements IModBusEvent {

    /** 上游为内部无参构造。 */
    public ModifyDefaultComponentsEvent() {
    }

    /**
     * 给指定物品的默认组件打补丁。
     *
     * @param item  物品（MC {@code ItemLike} 类型占位）
     * @param patch 补丁构建器回调（MC {@code DataComponentPatch.Builder} 占位）
     */
    public void modify(Object item, Consumer<Object> patch) {
        // BLOCKED-on-real-MC：真实补丁写入绑定 MC 注册表，无头环境为无操作占位。
    }

    /**
     * 给所有匹配谓词的物品打补丁。
     *
     * @param predicate 物品过滤谓词（MC {@code Item} 占位）
     * @param patch     补丁构建器回调（MC {@code DataComponentPatch.Builder} 占位）
     */
    public void modifyMatching(Predicate<? super Object> predicate, Consumer<Object> patch) {
        // BLOCKED-on-real-MC：无操作占位。
    }

    /**
     * @return 全部已注册物品流（BLOCKED-on-real-MC，返回空流占位）。
     */
    public Stream<Object> getAllItems() {
        return Stream.empty();
    }
}
