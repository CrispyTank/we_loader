package net.neoforged.neoforge.event.level;

/**
 * B2 NeoForge 游戏事件门面，对应上游
 * {@code net.neoforged.neoforge.event.level.ChunkEvent}。
 *
 * <p>上游声明 {@code ChunkEvent<T extends ChunkAccess> extends LevelEvent}，{@code ChunkAccess}
 * 为 MC 区块类型（未镜像），泛型边界在门面层以 {@code <T>} 占位；继承链对齐 {@link LevelEvent}。</p>
 *
 * <p>BLOCKED-on-real-MC：事件由真实 MC 世界/区块回调派发，无头 harness 不可触发；区块对象以
 * Object 占位，签名骨架自研，MC 对象未落地。</p>
 *
 * @param <T> 上游区块类型边界（MC {@code ChunkAccess} 占位）
 */
public abstract class ChunkEvent<T> extends LevelEvent {

    protected ChunkEvent() {
        super(null);
    }

    protected ChunkEvent(Object payload) {
        super(payload);
    }

    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Load<T> extends ChunkEvent<T> {
    }

    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Unload<T> extends ChunkEvent<T> {
    }
}
