package io.weloader.test;

import io.weloader.util.StdioTee;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * System.out/err 旁路 tee 离线校验：文本到达接收器、递归防护不回灌、接收器写失败隔离留痕、
 * 卸载还原原始流。tee 为 MC/控制台杂散输出的二级落盘通道；真实运行时杂散输出落盘效果
 * 仍需真实环境复核，本 harness 仅验证转发链路与隔离语义。
 */
public final class StdioTeeChecks {

    private StdioTeeChecks() {
    }

    public static void run() throws Exception {
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        try {
            checkForwardToSink();
            checkRecursionGuard();
            checkFailureIsolation();
            checkUninstallRestores(originalOut);
        } finally {
            StdioTee.uninstall();
            System.setOut(originalOut);
            System.setErr(originalErr);
            StdioTee.clearFailures();
        }
    }

    /** 写入被包装流后文本到达接收器。 */
    private static void checkForwardToSink() {
        List<String> sink = new ArrayList<>();
        StdioTee.install(sink::add);
        TestSuite.recordCheck(StdioTee.isInstalled(), "tee 安装后处于启用状态");

        System.out.println("tee-hello");
        System.err.println("tee-err");

        String joined = String.join("\n", sink);
        TestSuite.recordCheck(joined.contains("tee-hello"), "stdout 文本到达旁路接收器（探针）");
        TestSuite.recordCheck(joined.contains("tee-err"), "stderr 文本到达旁路接收器（探针）");
    }

    /** 递归防护：接收器内部回写标准流不再二次回灌，不形成环路。 */
    private static void checkRecursionGuard() throws Exception {
        List<String> sink = new ArrayList<>();
        AtomicInteger reentry = new AtomicInteger();
        StdioTee.install(line -> {
            reentry.incrementAndGet();
            // 回灌路径：接收器内部再写标准流；命中 ThreadLocal 守卫时应被短路，不递归。
            System.out.println("reentry:" + line);
            sink.add(line);
        });

        CountDownLatch done = new CountDownLatch(1);
        Thread t = new Thread(() -> {
            try {
                System.out.println("outer");
            } finally {
                done.countDown();
            }
        });
        t.start();
        TestSuite.recordCheck(done.await(2, TimeUnit.SECONDS), "tee 转发未死锁（2s 内完成）");
        // println 拆成“文本 + 换行”两次写，接收器按写入片段各被回调一次；递归守卫把回灌短路，
        // 回调次数有界（≤2），不会形成环路。
        TestSuite.recordCheck(reentry.get() > 0 && reentry.get() <= 2,
                "接收器回调次数有界（无递归回灌），实际 " + reentry.get());
        TestSuite.recordCheck(sink.stream().anyMatch(s -> s.contains("outer")),
                "外层写入文本被接收器记录");
    }

    /** 接收器写失败：记录失败探针，不向上抛、不破坏标准流。 */
    private static void checkFailureIsolation() {
        StdioTee.clearFailures();
        List<String> ok = new ArrayList<>();
        StdioTee.install(line -> {
            if (line.contains("boom")) {
                throw new RuntimeException("sink-down");
            }
            ok.add(line);
        });

        System.out.println("boom");
        System.out.println("fine");

        TestSuite.recordCheck(!StdioTee.getFailures().isEmpty(), "接收器失败已记入失败探针");
        TestSuite.recordCheck(ok.stream().anyMatch(s -> s.contains("fine")),
                "失败之后后续写入仍被正常接收器接收");
    }

    /** 卸载 tee：还原原始标准流，安装标志复位。 */
    private static void checkUninstallRestores(PrintStream originalOut) {
        StdioTee.uninstall();
        TestSuite.recordCheck(!StdioTee.isInstalled(), "卸载后 tee 处于停用状态");
        TestSuite.recordCheck(System.out == originalOut, "卸载后标准输出流还原为原始流");
    }
}
