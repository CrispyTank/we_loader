package net.neoforged.neoforgespi.locating;

import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * 模组文件提供者门面。对应上游 1.20.1 {@code net.minecraftforge.forgespi.locating.IModProvider}。
 *
 * <p>自研兼容实现：上游该 SPI 接口源码位于外部 FML/forgespi 制品，本壳成员由 1.20.1
 * 实现类（{@code AbstractModProvider}/{@code AbstractJarFileModProvider}）的 {@code @Override}
 * 方法与调用点反推；未能在源码直读的细节以占位标注，待复核（BLOCKED-on-real-MC）。</p>
 */
public interface IModProvider {

    /**
     * 校验给定模组文件是否有效。
     *
     * @param modFile 待校验文件
     * @return 有效返回 true
     */
    boolean isValid(IModFile modFile);

    /**
     * 扫描文件内类条目，向路径消费者上报。
     *
     * @param file          模组文件
     * @param pathConsumer 类路径消费者
     */
    void scanFile(IModFile file, Consumer<Path> pathConsumer);
}
