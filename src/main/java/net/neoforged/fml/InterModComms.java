package net.neoforged.fml;

import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * 模组间通信门面。对应上游 {@code net.neoforged.fml.InterModComms}。
 *
 * <p>自研兼容实现：消息记录建模；真实入队/派发链路待真实 MC 链路复核
 * （BLOCKED-on-real-MC）。</p>
 */
public final class InterModComms {

    private InterModComms() {
    }

    /**
     * IMC 消息记录。
     *
     * @param senderModId    发送方模组 id
     * @param modId          接收方模组 id
     * @param method         方法名
     * @param messageSupplier 消息供应商
     */
    public record IMCMessage(String senderModId, String modId, String method,
                             Supplier<?> messageSupplier) {
    }

    /**
     * 发送 IMC 到指定模组（发送方取活跃容器）。
     *
     * @param modId  接收方模组 id
     * @param method 方法名
     * @param thing  消息供应商
     * @return 是否入队（目标已加载）
     */
    public static boolean sendTo(String modId, String method, Supplier<?> thing) {
        return false;
    }

    /**
     * 发送 IMC 到指定模组。
     *
     * @param senderModId 发送方模组 id
     * @param modId      接收方模组 id
     * @param method     方法名
     * @param thing      消息供应商
     * @return 是否入队（目标已加载）
     */
    public static boolean sendTo(String senderModId, String modId, String method, Supplier<?> thing) {
        return false;
    }

    /**
     * 取指定模组的全部待处理消息。
     *
     * @param modId 模组 id
     * @return 消息流
     */
    public static Stream<IMCMessage> getMessages(String modId) {
        return Stream.empty();
    }

    /**
     * 按方法名谓词取待处理消息。
     *
     * @param modId         模组 id
     * @param methodMatcher 方法名谓词
     * @return 消息流
     */
    public static Stream<IMCMessage> getMessages(String modId, Predicate<String> methodMatcher) {
        return Stream.empty();
    }
}
