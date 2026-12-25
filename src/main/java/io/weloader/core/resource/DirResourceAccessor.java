package io.weloader.core.resource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 展开目录形态的资源访问器。
 */
public final class DirResourceAccessor implements ResourceAccessor {

    private final Path root;

    /**
     * 基于目录构造。
     *
     * @param root 模组根目录
     */
    public DirResourceAccessor(Path root) {
        this.root = root;
    }

    @Override
    public Set<String> entries() {
        Set<String> result = new LinkedHashSet<>();
        try (Stream<Path> stream = Files.walk(root)) {
            stream.filter(Files::isRegularFile).forEach(p -> {
                String rel = root.relativize(p).toString().replace('\\', '/');
                result.add(rel);
            });
        } catch (IOException ignored) {
            // 目录不可读时返回空集合，由上层记 WARN
        }
        return result;
    }

    @Override
    public boolean exists(String path) {
        return Files.exists(root.resolve(path));
    }

    @Override
    public byte[] read(String path) throws IOException {
        return Files.readAllBytes(root.resolve(path));
    }
}
