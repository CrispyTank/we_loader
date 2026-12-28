package net.neoforged.neoforge.event;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.IModBusEvent;

import java.util.List;
import java.util.Objects;

/**
 * B2 NeoForge 模组总线事件门面，对应上游
 * {@code net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent}。
 *
 * <p>上游在创意模式物品栏内容组装时触发；实现 {@code CreativeModeTab.Output}（MC 接口，
 * 未镜像），本门面直接暴露 {@code accept} 写入位。事件继承 {@link Event} 并实现
 * {@link IModBusEvent}（仅可在模组私有总线派发）；<b>不可取消</b>。</p>
 *
 * <p>BLOCKED-on-real-MC：物品栏 / ItemStack / 特性标志 / 权限上下文均绑定真实 MC 运行时，
 * 无头 harness 不可触发；MC 对象以 {@code Object} / 列表占位，访问器返回安全默认值，
 * 签名骨架自研，未落地 MC 类型。</p>
 */
public final class BuildCreativeModeTabContentsEvent extends Event implements IModBusEvent {

    /** 上游为内部构造（tab / tabKey / parameters / parentEntries / searchEntries），MC 入参占位。 */
    public BuildCreativeModeTabContentsEvent() {
    }

    /** @return 当前正在填充的创意模式物品栏（BLOCKED-on-real-MC，返回 null 占位）。 */
    public Object getTab() {
        return null;
    }

    /** @return 当前物品栏的 ResourceKey（BLOCKED-on-real-MC，返回 null 占位）。 */
    public Object getTabKey() {
        return null;
    }

    /** @return 启用的特性标志集（BLOCKED-on-real-MC，返回 null 占位）。 */
    public Object getFlags() {
        return null;
    }

    /** @return 物品栏展示参数（BLOCKED-on-real-MC，返回 null 占位）。 */
    public Object getParameters() {
        return null;
    }

    /** @return 当前本地玩家是否有权限（BLOCKED-on-real-MC，返回 false 占位）。 */
    public boolean hasPermissions() {
        return false;
    }

    /** @return 父栏条目不可变有序集合（BLOCKED-on-real-MC，返回空列表占位）。 */
    public List<Object> getParentEntries() {
        return List.of();
    }

    /** @return 搜索栏条目不可变有序集合（BLOCKED-on-real-MC，返回空列表占位）。 */
    public List<Object> getSearchEntries() {
        return List.of();
    }

    /**
     * 尾部追加条目（对应上游 {@code CreativeModeTab.Output#accept}）。
     *
     * @param newEntry  条目 ItemStack（MC 类型占位）
     * @param visibility 栏位可见性（MC 类型占位）
     */
    public void accept(Object newEntry, Object visibility) {
        // BLOCKED-on-real-MC：真实写入绑定 MC 物品栏条目集合，无头环境为无操作占位。
        Objects.requireNonNull(newEntry);
    }

    /**
     * 在指定已有条目之后插入新条目。
     *
     * @param existingEntry 已有条目（MC 类型占位）
     * @param newEntry      新条目（MC 类型占位）
     * @param visibility    栏位可见性（MC 类型占位）
     */
    public void insertAfter(Object existingEntry, Object newEntry, Object visibility) {
        // BLOCKED-on-real-MC：无操作占位。
    }

    /**
     * 在指定已有条目之前插入新条目。
     *
     * @param existingEntry 已有条目（MC 类型占位）
     * @param newEntry      新条目（MC 类型占位）
     * @param visibility    栏位可见性（MC 类型占位）
     */
    public void insertBefore(Object existingEntry, Object newEntry, Object visibility) {
        // BLOCKED-on-real-MC：无操作占位。
    }

    /**
     * 在栏位内容最前面插入新条目。
     *
     * @param newEntry   新条目（MC 类型占位）
     * @param visibility 栏位可见性（MC 类型占位）
     */
    public void insertFirst(Object newEntry, Object visibility) {
        // BLOCKED-on-real-MC：无操作占位。
    }

    /**
     * 移除指定条目。
     *
     * @param existingEntry 已有条目（MC 类型占位）
     * @param visibility    栏位可见性（MC 类型占位）
     */
    public void remove(Object existingEntry, Object visibility) {
        // BLOCKED-on-real-MC：无操作占位。
    }
}
