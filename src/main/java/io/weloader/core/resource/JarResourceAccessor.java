package io.weloader.core.resource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * jar 包形态的资源访问器。
 */
public final class JarResourceAccessor implements ResourceAccessor {

    private final JarFile jarFile;

    /**
     * 基于 JarFile 构造。
     *
     * @param jarFile 已打开的 jar 文件
     */
    public JarResourceAccessor(JarFile jarFile) {
        this.jarFile = jarFile;
    }

    @Override
    public Set<String> entries() {
        Set<String> result = new LinkedHashSet<>();
        Enumeration<JarEntry> en = jarFile.entries();
        while (en.hasMoreElements()) {
            result.add(en.nextElement().getName());
        }
        return result;
    }

    @Override
    public boolean exists(String path) {
        return jarFile.getJarEntry(path) != null;
    }

    @Override
    public byte[] read(String path) throws IOException {
        JarEntry entry = jarFile.getJarEntry(path);
        if (entry == null) {
            throw new IOException("jar 内资源不存在: " + path);
        }
        try (InputStream in = jarFile.getInputStream(entry);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }
}
