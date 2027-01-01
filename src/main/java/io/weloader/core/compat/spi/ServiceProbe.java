package io.weloader.core.compat.spi;

import io.weloader.util.Log;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/**
 * SPI/ServiceLoader 探测辅助（beta.9）。
 *
 * <p>模组静态初始化经 {@link ServiceLoader#load(Class, ClassLoader)} 查找 provider；TCCL 切换后
 * 加载器应能枚举到模组 jar 内 {@code META-INF/services/<接口名>}。provider 缺失时按分类标签留痕：
 * 记录服务接口名、TCCL 名与已挂 URL 计数，避免裸 NPE / NoSuchElementException 逃逸到模组初始化归类。
 * 真机 provider 构件缺失仍如实标注；本工具不伪造 provider 存在。</p>
 */
public final class ServiceProbe {

    private ServiceProbe() {
    }

    /**
     * 经给定 TCCL 枚举某服务接口的全部 provider。
     *
     * @param service 服务接口类
     * @param tccl    线程上下文类加载器（ServiceLoader 查找用）
     * @param <S>     服务类型
     * @return 已加载 provider 列表（可能为空，不抛裸异常）
     */
    public static <S> List<S> loadProviders(Class<S> service, ClassLoader tccl) {
        List<S> providers = new ArrayList<>();
        try {
            ServiceLoader<S> loader = ServiceLoader.load(service, tccl);
            for (S provider : loader) {
                providers.add(provider);
            }
        } catch (Throwable t) {
            Log.warn("[SPI-PROBE] 服务 provider 枚举异常: " + service.getName()
                    + " TCCL=" + tcclName(tccl) + " 异常=" + t.getClass().getSimpleName()
                    + ": " + t.getMessage());
            return providers;
        }
        if (providers.isEmpty()) {
            Log.warn("[SPI-PROBE] 未发现服务 provider: " + service.getName()
                    + " TCCL=" + tcclName(tccl) + " 已挂 URL 计数=" + urlCount(tccl));
        }
        return providers;
    }

    private static String tcclName(ClassLoader tccl) {
        return tccl == null ? "null" : tccl.getClass().getSimpleName();
    }

    private static int urlCount(ClassLoader tccl) {
        if (tccl instanceof URLClassLoader urlClassLoader) {
            URL[] urls = urlClassLoader.getURLs();
            return urls == null ? 0 : urls.length;
        }
        return -1;
    }
}
