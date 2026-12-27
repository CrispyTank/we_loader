package net.neoforged.neoforge.registries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 每注册表注册事件壳。对应上游 {@code RegisterEvent}。
 *
 * <p>B1 纯事件壳：内存记录已登记的供应商；真实写入 MC Registry 为 B2
 *（BLOCKED-on-real-MC）。</p>
 */
public final class RegisterEvent {

    /**
     * 单注册表注册助手。
     */
    public static final class RegisterHelper {
        private final ResourceLocation registry;
        private final List<Entry> entries = new ArrayList<>();

        private RegisterHelper(ResourceLocation registry) {
            this.registry = registry;
        }

        /**
         * 登记一个条目。
         *
         * @param id       条目 id
         * @param supplier 值供应商
         * @param <T>      值类型
         */
        public <T> void register(ResourceLocation id, Supplier<? extends T> supplier) {
            entries.add(new Entry(id, supplier));
        }

        /**
         * @return 注册表 id
         */
        public ResourceLocation getRegistry() {
            return registry;
        }

        /**
         * @return 已登记条目
         */
        public List<Entry> getEntries() {
            return new ArrayList<>(entries);
        }
    }

    /**
     * 已登记条目记录。
     *
     * @param id       条目 id
     * @param supplier 值供应商
     */
    public record Entry(ResourceLocation id, Supplier<?> supplier) {
    }

    private final List<Entry> entries = new ArrayList<>();

    /**
     * 登记条目到指定注册表。
     *
     * @param registry 注册表 id
     * @param id       条目 id
     * @param supplier 值供应商
     * @param <T>      值类型
     */
    public <T> void register(ResourceLocation registry, ResourceLocation id, Supplier<? extends T> supplier) {
        entries.add(new Entry(id, supplier));
    }

    /**
     * 通过助手回调登记一组条目。
     *
     * @param registry 注册表 id
     * @param consumer 助手回调
     */
    public void register(ResourceLocation registry, Consumer<RegisterHelper> consumer) {
        RegisterHelper helper = new RegisterHelper(registry);
        consumer.accept(helper);
        entries.addAll(helper.getEntries());
    }

    /**
     * @return 全部已登记条目
     */
    public List<Entry> getEntries() {
        return new ArrayList<>(entries);
    }
}
