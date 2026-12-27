package net.neoforged.neoforge.capabilities;

import java.util.ArrayList;
import java.util.List;

/**
 * 能力注册事件壳。对应上游 {@code RegisterCapabilitiesEvent}。
 *
 * <p>B1 纯事件壳：内存记录已登记的提供函数；真实能力挂接到 MC 对象为 B2
 *（BLOCKED-on-real-MC）。重载全集以上游能力源码为准，待复核。</p>
 */
public final class RegisterCapabilitiesEvent {

    private final List<Entry> blockProviders = new ArrayList<>();
    private final List<Entry> blockEntityProviders = new ArrayList<>();
    private final List<Entry> entityProviders = new ArrayList<>();
    private final List<Entry> itemProviders = new ArrayList<>();

    /** 已登记记录。 */
    public record Entry(Object type, Object capability, Object provider) {
    }

    /**
     * 登记方块能力提供函数。
     *
     * @param type     方块类型占位
     * @param capability 能力标识
     * @param provider 提供函数
     */
    public void registerBlock(Object type, Object capability, IBlockCapabilityProvider<?> provider) {
        blockProviders.add(new Entry(type, capability, provider));
    }

    /**
     * 登记方块实体能力提供函数。
     *
     * @param type     方块实体类型占位
     * @param capability 能力标识
     * @param provider 提供函数
     */
    public void registerBlockEntity(Object type, Object capability, ICapabilityProvider<?, ?, ?> provider) {
        blockEntityProviders.add(new Entry(type, capability, provider));
    }

    /**
     * 登记实体能力提供函数。
     *
     * @param type     实体类型占位
     * @param capability 能力标识
     * @param provider 提供函数
     */
    public void registerEntity(Object type, Object capability, ICapabilityProvider<?, ?, ?> provider) {
        entityProviders.add(new Entry(type, capability, provider));
    }

    /**
     * 登记物品能力提供函数。
     *
     * @param type     物品类型占位
     * @param capability 能力标识
     * @param provider 提供函数
     */
    public void registerItem(Object type, Object capability, ICapabilityProvider<?, ?, ?> provider) {
        itemProviders.add(new Entry(type, capability, provider));
    }

    /** @return 已登记方块提供函数 */
    public List<Entry> getBlockProviders() {
        return new ArrayList<>(blockProviders);
    }

    /** @return 已登记方块实体提供函数 */
    public List<Entry> getBlockEntityProviders() {
        return new ArrayList<>(blockEntityProviders);
    }

    /** @return 已登记实体提供函数 */
    public List<Entry> getEntityProviders() {
        return new ArrayList<>(entityProviders);
    }

    /** @return 已登记物品提供函数 */
    public List<Entry> getItemProviders() {
        return new ArrayList<>(itemProviders);
    }
}
