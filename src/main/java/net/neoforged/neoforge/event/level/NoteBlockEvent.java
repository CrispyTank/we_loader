package net.neoforged.neoforge.event.level;
import net.neoforged.bus.api.ICancellableEvent;

import net.neoforged.neoforge.event.level.BlockEvent;

/** B2 NeoForge 游戏事件门面，对应上游 net.neoforged.neoforge.event.level.NoteBlockEvent。BLOCKED-on-real-MC：事件由真实 MC 世界/实体/客户端回调派发，无头 harness 不可触发；事件对象字段以 Object 占位，签名骨架自研，MC 对象未落地。 */
public abstract class NoteBlockEvent extends BlockEvent {
    protected NoteBlockEvent() { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Play extends NoteBlockEvent implements ICancellableEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static class Change extends NoteBlockEvent implements ICancellableEvent { }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static enum Note {
        F_SHARP, G, G_SHARP, A, A_SHARP, B, C, C_SHARP, D, D_SHARP, E, F;
    }
    /** B2 嵌套事件/回调门面（BLOCKED-on-real-MC，无头环境未验证） */
    public static enum Octave {
        LOW, MID, HIGH;
    }
}
