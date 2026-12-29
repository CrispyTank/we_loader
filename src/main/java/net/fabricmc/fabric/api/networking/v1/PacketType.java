package net.fabricmc.fabric.api.networking.v1;

import net.fabricmc.fabric.api.util.Identifier;
import java.util.function.Function;

/**
 * B2 兼容门面，对应上游 {@code net.fabricmc.fabric.api.networking.v1.PacketType}。
 *
 * <p>BLOCKED-on-real-MC：绑定 MC 运行时的缓冲区读写、分包序列化在无头环境未验证；
 * 签名骨架自研，MC {@code PacketByteBuf} 以 {@code Object} 占位，构造读取函数以
 * {@code Function<Object, T>} 表达。</p>
 *
 * @param <T> the packet type
 */
public final class PacketType<T extends FabricPacket> {
    private final Identifier id;
    private final Function<Object, T> constructor;

    private PacketType(Identifier id, Function<Object, T> constructor) {
        this.id = id;
        this.constructor = constructor;
    }

    /**
     * Creates a new packet type.
     *
     * @param id          the channel ID used for the packets
     * @param constructor the reader that reads the received buffer
     * @param <P>         the type of the packet
     * @return the newly created type
     */
    public static <P extends FabricPacket> PacketType<P> create(Identifier id, Function<Object, P> constructor) {
        return new PacketType<>(id, constructor);
    }

    /**
     * Returns the identifier of the channel used to send the packet.
     *
     * @return the identifier of the associated channel
     */
    public Identifier getId() {
        return id;
    }

    /**
     * Reads the packet from the buffer.
     *
     * @param buf the buffer
     * @return the packet
     */
    public T read(Object buf) {
        return constructor.apply(buf);
    }
}
