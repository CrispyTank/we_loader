package net.neoforged.neoforgespi.locating;

import java.util.List;
import java.util.Map;

/**
 * 模组定位器门面。对应上游 1.20.1 {@code net.minecraftforge.forgespi.locating.IModLocator}。
 *
 * <p>自研兼容实现：SPI 接口源码位于外部 FML/forgespi 制品；成员由 1.20.1 实现类
 * （{@code AbstractJarFileModLocator}）与 {@code ModDiscoverer} 调用点反推。
 * 异常句柄类型（{@code ModFileLoadingException}）未在本地建模，以 {@code Object} 占位，待复核。</p>
 */
public interface IModLocator extends IModProvider {

    /**
     * 定位结果记录：成功文件或异常句柄。
     *
     * @param file 成功定位的文件；异常时为 null
     * @param ex   定位异常句柄（ModFileLoadingException 占位）；成功时为 null
     */
    record ModFileOrException(IModFile file, Object ex) {
    }

    /**
     * @return 定位器名（用于日志/标识）
     */
    String name();

    /**
     * 注入启动参数。
     *
     * @param arguments 启动参数表
     */
    void initArguments(Map<String, ?> arguments);

    /**
     * 扫描候选模组文件。
     *
     * @return 定位结果列表
     */
    List<ModFileOrException> scanMods();
}
