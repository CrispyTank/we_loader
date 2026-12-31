package io.weloader.util;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * {@code System.out / System.err} 二级旁路 tee（受控、非递归、不阻塞）。
 *
 * <p>把原始标准流包装成同时写「原始流 + 日志文件接收器」的旁路；用于把 MC / 控制台杂散输出
 * 二级落盘。与加载器自身日志（{@link Log#emit} 直打文件接收器）的口径差异：</p>
 * <ul>
 *   <li>加载器自身日志已经过 {@code Log.emit} 带阶段/级别前缀直写文件接收器；tee 再把控制台
 *     回显的同一行旁路到文件接收器，属预期内的二级重复，不做去重；</li>
 *   <li>tee 只转发流文本，不追加阶段前缀、不过滤级别；</li>
 *   <li>接收器写入失败仅记入失败探针，不向上抛、不卡死标准流。</li>
 * </ul>
 *
 * <p>递归防护：进入 tee 转发后置 ThreadLocal 标记，回灌路径（接收器内部又触发标准流输出）
 * 命中标记时只写原始流、不再回灌接收器，避免日志环路。</p>
 *
 * <p>非阻塞：转发为同步短写，不引入额外队列/线程；接收器与原始流逐行 flush 由既有
 * {@link PrintStream} / {@link LogFileSink} 语义保证。缺省不安装；测试可注入探针接收器。</p>
 *
 * <p>边界：本 tee 不解析 MC 日志格式、不做着色/截断；真实 MC 杂散输出落盘效果在真实运行时
 * 复核，离线 harness 仅验证转发链路与递归/失败隔离。</p>
 */
public final class StdioTee {

    private static final ThreadLocal<Boolean> IN_TEE = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final List<String> failures = Collections.synchronizedList(new ArrayList<>());

    private static PrintStream originalOut;
    private static PrintStream originalErr;
    private static PrintStream wrappedOut;
    private static PrintStream wrappedErr;
    private static Consumer<String> sink;
    private static volatile boolean installed;

    private StdioTee() {
    }

    /**
     * 安装 tee，接收器回写到加载器当前文件接收器（若已打开）。
     */
    public static void install() {
        LogFileSink fileSink = Log.internalFileSink();
        install(fileSink == null ? null : fileSink::write);
    }

    /**
     * 安装 tee，接收器由调用方注入（测试探针接缝）。
     *
     * @param consumer 文本接收器；null 时旁路只写原始流、不落盘
     */
    public static synchronized void install(Consumer<String> consumer) {
        if (installed) {
            uninstall();
        }
        originalOut = System.out;
        originalErr = System.err;
        sink = consumer;
        OutputStream out = new TeeOutputStream(originalOut, true);
        OutputStream err = new TeeOutputStream(originalErr, false);
        wrappedOut = new PrintStream(out, true, Charset.defaultCharset());
        wrappedErr = new PrintStream(err, true, Charset.defaultCharset());
        System.setOut(wrappedOut);
        System.setErr(wrappedErr);
        installed = true;
    }

    /** 卸载 tee，恢复原始标准流。 */
    public static synchronized void uninstall() {
        if (!installed) {
            return;
        }
        System.setOut(originalOut);
        System.setErr(originalErr);
        wrappedOut = null;
        wrappedErr = null;
        originalOut = null;
        originalErr = null;
        sink = null;
        installed = false;
    }

    /** @return tee 是否处于安装状态 */
    public static boolean isInstalled() {
        return installed;
    }

    /** @return 接收器写入失败原因不可变列表（探针用） */
    public static List<String> getFailures() {
        synchronized (failures) {
            return new ArrayList<>(failures);
        }
    }

    /** 清空失败探针（测试隔离用）。 */
    public static void clearFailures() {
        synchronized (failures) {
            failures.clear();
        }
    }

    /** tee 输出流：字节同时写原始流与接收器，递归标记内不回灌。 */
    private static final class TeeOutputStream extends OutputStream {

        private final PrintStream delegate;
        private final boolean isOut;

        private TeeOutputStream(PrintStream delegate, boolean isOut) {
            this.delegate = delegate;
            this.isOut = isOut;
        }

        @Override
        public void write(int b) {
            forward(new byte[]{(byte) b}, 0, 1);
        }

        @Override
        public void write(byte[] buf, int off, int len) {
            forward(buf, off, len);
        }

        private void forward(byte[] buf, int off, int len) {
            // 原始流始终转发，保证控制台行为不被旁路破坏。
            if (delegate != null) {
                delegate.write(buf, off, len);
            }
            if (IN_TEE.get()) {
                return;
            }
            Consumer<String> target = sink;
            if (target == null) {
                return;
            }
            IN_TEE.set(Boolean.TRUE);
            try {
                String text = new String(buf, off, len, Charset.defaultCharset());
                target.accept(text);
            } catch (Throwable t) {
                String reason = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                failures.add((isOut ? "out" : "err") + ": " + reason);
            } finally {
                IN_TEE.set(Boolean.FALSE);
            }
        }
    }
}
