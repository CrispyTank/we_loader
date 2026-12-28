package net.neoforged.neoforge.event.level;

/**
 * B2 NeoForge 游戏事件门面，对应上游
 * {@code net.neoforged.neoforge.event.level.ChunkDataEvent}。
 *
 * <p>上游声明 {@code ChunkDataEvent extends ChunkEvent<ChunkAccess>}，继承链对齐
 * {@link ChunkEvent}；{@code ChunkAccess} 为 MC 区块类型（未镜像）。</p>
 *
 * <p>BLOCKED-on-real-MC：事件由真实 MC 世界/区块数据回调派发，无头 harness 不可触发；区块对象以
 * Object 占位，签名骨架自研，MC 对象未落地。</p>
 */
public abstract class ChunkDataEvent extends ChunkEvent<Object> {

    protected ChunkDataEvent() {
        super(null);
    }

    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Load extends ChunkDataEvent {
    }

    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Save extends ChunkDataEvent {
    }
}
