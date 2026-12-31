package io.weloader.core.compat.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.weloader.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ModMenu 门面注册表（接缝记录层）。
 *
 * <p>记录每个模组登记的 {@link ModMenuApi} 实例：其主配置界面工厂、按模组 id 索引的提供表，
 * 以及 badge 消费者回调期间收到的模组 id 列表，留痕可查。注册表只做接缝记录；真实 Mods
 * 面板读取、界面弹出与配置界面求值是后续 MC 集成，标 {@code BLOCKED-on-real-MC}。</p>
 *
 * <p>线程安全：单例 + synchronized 方法；注册过程中每个阶段独立 try/catch，单个阶段失败
 * 仅留痕 {@link Log#warn}，不把异常抛回主线程，也不阻断其他阶段/其他模组。</p>
 */
public final class ModMenuApiRegistry {

    /**
     * 单模组登记条目（不可变）。
     *
     * @param modId            模组 id
     * @param api              原始 ModMenuApi 实例
     * @param configFactory    主配置界面工厂；可为 null（工厂调用失败或上游返回 null）
     * @param providedFactories 提供表：模组 id → 工厂；不可变拷贝
     * @param badges           badge 消费者回调期间收到的标识列表；不可变拷贝
     */
    public record Entry(String modId,
                        ModMenuApi api,
                        ConfigScreenFactory<?> configFactory,
                        Map<String, ConfigScreenFactory<?>> providedFactories,
                        List<String> badges) {

        public Entry {
            providedFactories = Collections.unmodifiableMap(new LinkedHashMap<>(providedFactories));
            badges = Collections.unmodifiableList(new ArrayList<>(badges));
        }
    }

    private static final ModMenuApiRegistry INSTANCE = new ModMenuApiRegistry();

    private final Map<String, Entry> entries = new LinkedHashMap<>();

    private ModMenuApiRegistry() {
    }

    /**
     * @return 注册表单例
     */
    public static ModMenuApiRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * 登记一个模组的 ModMenuApi 实例。
     *
     * <p>分三阶段独立容错：读取主工厂、拷贝提供表、回调 badge 消费者；任一阶段抛 Throwable
     * 仅留痕，不阻断其余阶段，也不抛到主线程。</p>
     *
     * @param modId 模组 id
     * @param api   ModMenuApi 实例；null 视为无效登记直接返回
     */
    public synchronized void register(String modId, ModMenuApi api) {
        if (modId == null || modId.isBlank() || api == null) {
            return;
        }

        ConfigScreenFactory<?> factory = null;
        try {
            factory = api.getModConfigScreenFactory();
        } catch (Throwable t) {
            Log.warn("ModMenu 主工厂读取失败，已记为 null: " + modId + " "
                    + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
        }

        Map<String, ConfigScreenFactory<?>> provided = Collections.emptyMap();
        try {
            Map<String, ConfigScreenFactory<?>> raw = api.getProvidedConfigScreenFactories();
            if (raw != null) {
                provided = Collections.unmodifiableMap(new LinkedHashMap<>(raw));
            }
        } catch (Throwable t) {
            Log.warn("ModMenu 提供表读取失败，已记为空表: " + modId + " "
                    + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
            provided = Collections.emptyMap();
        }

        List<String> badges = new ArrayList<>();
        try {
            api.attachModpackBadges(badges::add);
        } catch (Throwable t) {
            Log.warn("ModMenu badge 回调失败，已跳过: " + modId + " "
                    + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
        }

        entries.put(modId, new Entry(modId, api, factory, provided, badges));
    }

    /**
     * @param modId 模组 id
     * @return 对应条目；未登记返回 null
     */
    public synchronized Entry get(String modId) {
        return entries.get(modId);
    }

    /**
     * @return 全量条目不可变视图（按登记顺序）
     */
    public synchronized List<Entry> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(entries.values()));
    }

    /**
     * @return 已登记条目数
     */
    public synchronized int size() {
        return entries.size();
    }

    /**
     * 便捷查询：取模组主配置工厂；未登记或工厂为 null 时返回 null。
     *
     * @param modId 模组 id
     * @return 主配置工厂；可为 null
     */
    public synchronized ConfigScreenFactory<?> getConfigFactory(String modId) {
        Entry e = entries.get(modId);
        return e == null ? null : e.configFactory();
    }

    /**
     * 便捷查询：取模组提供表；未登记返回空表。
     *
     * @param modId 模组 id
     * @return 提供表不可变视图
     */
    public synchronized Map<String, ConfigScreenFactory<?>> getProvidedFactories(String modId) {
        Entry e = entries.get(modId);
        return e == null ? Collections.emptyMap() : e.providedFactories();
    }

    /**
     * 便捷查询：取模组 badge 标识列表；未登记返回空表。
     *
     * @param modId 模组 id
     * @return badge 列表不可变视图
     */
    public synchronized List<String> getBadges(String modId) {
        Entry e = entries.get(modId);
        return e == null ? Collections.emptyList() : e.badges();
    }

    /**
     * 清空注册表（测试隔离用）。
     */
    public synchronized void clear() {
        entries.clear();
    }
}
