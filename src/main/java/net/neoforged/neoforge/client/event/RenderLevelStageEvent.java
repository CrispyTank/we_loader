package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;

/**
 * 客户端事件门面（B2 保真度镜像）。对应上游 {@code RenderLevelStageEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端渲染/输入/音频回调派发，无头 harness 不可触发；MC 对象以 Object 占位。</p>
 */
public abstract class RenderLevelStageEvent extends net.neoforged.bus.api.Event {

    public static class AfterSky extends RenderLevelStageEvent {
    }

    public static class AfterOpaqueBlocks extends RenderLevelStageEvent {
    }

    public static class AfterEntities extends RenderLevelStageEvent {
    }

    public static class AfterTranslucentBlocks extends RenderLevelStageEvent {
    }

    public static class AfterTripwireBlocks extends RenderLevelStageEvent {
    }

    public static class AfterParticles extends RenderLevelStageEvent {
    }

    public static class AfterWeather extends RenderLevelStageEvent {
    }

    public static class AfterLevel extends RenderLevelStageEvent {
    }
}
