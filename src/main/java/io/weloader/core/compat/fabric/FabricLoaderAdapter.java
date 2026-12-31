package io.weloader.core.compat.fabric;

import io.weloader.core.compat.CompatRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.EntrypointContainer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.MappingResolver;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.ObjectShare;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Fabric Loader 门面内部适配器：实现 {@link FabricLoader} 接口，单例挂载到门面
 * {@link FabricLoader#getInstance()}。
 *
 * <p>所有数据方法委托内部 {@link CompatRegistry} 已登记的真实模组容器/元数据，不新增假数据；
 * 适配器自身只做「内部容器 → 门面容器」的包装与安全默认值回落。未建模的能力（嵌套父模组链路、
 * 真实映射解析、游戏实例等）按 C5 已知缺口返回空/占位，不抛裸异常。</p>
 */
public final class FabricLoaderAdapter implements FabricLoader {

    /** 适配器单例；门面 {@code getInstance()} 直接返回此实例。 */
    public static final FabricLoaderAdapter INSTANCE = new FabricLoaderAdapter();

    private FabricLoaderAdapter() {
    }

    @Override
    public <T> List<T> getEntrypoints(String key, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (EntrypointContainer<T> container : getEntrypointContainers(key, type)) {
            result.add(container.getEntrypoint());
        }
        return result;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type) {
        List<EntrypointContainer<T>> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.successfulAll()) {
            Object instance = c.getInstance();
            if (instance != null && type.isInstance(instance)) {
                ModContainer facade = new FabricModContainer(c);
                String definition = c.getMetadata().getId();
                result.add(new FabricEntrypointContainer<>(facade, (T) instance, definition));
            }
        }
        return result;
    }

    @Override
    public <T> void invokeEntrypoints(String key, Class<T> type, Consumer<? super T> invoker) {
        if (invoker == null) {
            return;
        }
        for (T entrypoint : getEntrypoints(key, type)) {
            try {
                invoker.accept(entrypoint);
            } catch (Throwable t) {
                io.weloader.util.Log.error("Fabric 入口回调失败，已隔离: " + t.getMessage());
            }
        }
    }

    @Override
    public ObjectShare getObjectShare() {
        return CompatRegistry.objectShare();
    }

    @Override
    public MappingResolver getMappingResolver() {
        // C5 已知缺口：真实 intermediary/official 命名空间映射表与运行时反混淆在无头环境未取得，
        // 返回上游等价的空占位实现；类名/字段/方法名/描述符均原样回落。
        return MappingResolver.EMPTY;
    }

    @Override
    public Optional<ModContainer> getModContainer(String modId) {
        return CompatRegistry.successfulById(modId).map(FabricModContainer::new);
    }

    @Override
    public Collection<ModContainer> getAllMods() {
        List<ModContainer> result = new ArrayList<>();
        for (io.weloader.mod.ModContainer c : CompatRegistry.successfulAll()) {
            result.add(new FabricModContainer(c));
        }
        return result;
    }

    @Override
    public boolean isModLoaded(String modId) {
        return CompatRegistry.isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return false;
    }

    @Override
    public EnvType getEnvironmentType() {
        return EnvType.CLIENT;
    }

    @Override
    public Object getGameInstance() {
        // C5 已知缺口：无头链路不持有真实游戏实例。
        return null;
    }

    @Override
    public Path getGameDir() {
        return CompatRegistry.gameDir();
    }

    @Override
    public java.io.File getGameDirectory() {
        Path dir = CompatRegistry.gameDir();
        return dir == null ? null : dir.toFile();
    }

    @Override
    public Path getConfigDir() {
        return CompatRegistry.configDir();
    }

    @Override
    public java.io.File getConfigDirectory() {
        Path dir = CompatRegistry.configDir();
        return dir == null ? null : dir.toFile();
    }

    @Override
    public String[] getLaunchArguments(boolean sanitize) {
        return CompatRegistry.launchArguments();
    }
}
