package net.neoforged.neoforge.data.event;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.IModBusEvent;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Set;

/**
 * 数据包收集事件门面。对应上游 1.20.1
 * {@code net.minecraftforge.data.event.GatherDataEvent}。
 *
 * <p>自研兼容实现：事件层级与访问器签名按 1.20.1 上游源码对齐，属模组私有总线事件。
 * DataGenerator / ExistingFileHelper / HolderLookup.Provider 等 MC 数据层对象以
 * {@code Object} 占位，真实数据生成链路 BLOCKED-on-real-MC。</p>
 */
public class GatherDataEvent extends Event implements IModBusEvent {

    private final ModContainer modContainer;
    private final Object dataGenerator;
    private final Object config;
    private final Object existingFileHelper;

    /**
     * @param modContainer      所属容器
     * @param dataGenerator     数据生成器（DataGenerator 占位）
     * @param dataGeneratorConfig 生成器配置（DataGeneratorConfig 占位）
     * @param existingFileHelper 既有文件助手（占位）
     */
    public GatherDataEvent(ModContainer modContainer, Object dataGenerator,
                           Object dataGeneratorConfig, Object existingFileHelper) {
        this.modContainer = modContainer;
        this.dataGenerator = dataGenerator;
        this.config = dataGeneratorConfig;
        this.existingFileHelper = existingFileHelper;
    }

    /**
     * @return 所属模组容器
     */
    public ModContainer getModContainer() {
        return modContainer;
    }

    /**
     * @return 输入路径集合（配置占位，待复核）
     */
    public Collection<Path> getInputs() {
        return java.util.List.of();
    }

    /**
     * @return 数据生成器（占位）
     */
    public Object getGenerator() {
        return dataGenerator;
    }

    /**
     * @return 既有文件助手（占位）
     */
    public Object getExistingFileHelper() {
        return existingFileHelper;
    }

    /**
     * @return 注册表查找提供者（CompletableFuture 占位，待复核）
     */
    public Object getLookupProvider() {
        return null;
    }

    /**
     * @return 是否包含服务端数据
     */
    public boolean includeServer() {
        return false;
    }

    /**
     * @return 是否包含客户端数据
     */
    public boolean includeClient() {
        return false;
    }

    /**
     * @return 是否为开发环境数据
     */
    public boolean includeDev() {
        return false;
    }

    /**
     * @return 是否生成报告
     */
    public boolean includeReports() {
        return false;
    }

    /**
     * @return 是否校验数据
     */
    public boolean validate() {
        return false;
    }

    /**
     * 数据生成器配置记录门面。对应上游 1.20.1
     * {@code GatherDataEvent.DataGeneratorConfig}。
     */
    public static class DataGeneratorConfig {

        private final Set<String> mods;
        private final Path path;
        private final Collection<Path> inputs;
        private final Object lookupProvider;
        private final boolean server;
        private final boolean client;
        private final boolean dev;
        private final boolean reports;
        private final boolean validate;
        private final boolean flat;

        /**
         * @param mods           参与模组 id 集合
         * @param path           输出目录
         * @param inputs         输入路径
         * @param lookupProvider 注册表查找提供者（CompletableFuture 占位，待复核）
         * @param server         服务端数据
         * @param client         客户端数据
         * @param dev            开发环境
         * @param reports        报告生成
         * @param validate       数据校验
         * @param flat           扁平输出
         */
        public DataGeneratorConfig(Set<String> mods, Path path, Collection<Path> inputs,
                                   Object lookupProvider, boolean server, boolean client,
                                   boolean dev, boolean reports, boolean validate, boolean flat) {
            this.mods = mods;
            this.path = path;
            this.inputs = inputs;
            this.lookupProvider = lookupProvider;
            this.server = server;
            this.client = client;
            this.dev = dev;
            this.reports = reports;
            this.validate = validate;
            this.flat = flat;
        }

        /** @return 输入路径集合 */
        public Collection<Path> getInputs() {
            return inputs;
        }

        /** @return 参与模组 id 集合 */
        public Set<String> getMods() {
            return mods;
        }

        /** @return 是否扁平输出 */
        public boolean isFlat() {
            return flat || getMods().size() == 1;
        }
    }
}
