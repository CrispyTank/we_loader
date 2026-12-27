package net.neoforged.neoforge.registries;

/**
 * 注册表构建器壳。对应上游 {@code RegistryBuilder}。
 *
 * <p>B1 纯对象模型：保留注册表名与属性位；{@link #build()} 真实构造 MC Registry 为 B2，
 * 无头环境返回 null。</p>
 */
public final class RegistryBuilder {

    private final ResourceLocation registryName;
    private boolean sync;
    private boolean keep;

    /**
     * @param registryName 注册表名
     */
    public RegistryBuilder(ResourceLocation registryName) {
        this.registryName = registryName;
    }

    /**
     * @param sync 是否同步到客户端
     * @return 构建器自身
     */
    public RegistryBuilder sync(boolean sync) {
        this.sync = sync;
        return this;
    }

    /**
     * @param keep 是否保留未知条目
     * @return 构建器自身
     */
    public RegistryBuilder keep(boolean keep) {
        this.keep = keep;
        return this;
    }

    /**
     * @return 注册表名
     */
    public ResourceLocation getRegistryName() {
        return registryName;
    }

    /**
     * @return 是否同步
     */
    public boolean isSync() {
        return sync;
    }

    /**
     * @return 是否保留
     */
    public boolean isKeep() {
        return keep;
    }

    /**
     * 构造真实注册表。
     *
     * @return MC 注册表实例；B2 接缝，无头环境返回 null
     */
    public Object build() {
        return null;
    }
}
