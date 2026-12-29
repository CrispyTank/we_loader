package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * 客户端事件门面（B2 保真度镜像）。对应上游 {@code ScreenEvent}。
 *
 * <p>BLOCKED-on-real-MC：由真实 MC 客户端渲染/输入/音频回调派发，无头 harness 不可触发；MC 对象以 Object 占位。</p>
 */
public abstract class ScreenEvent extends net.neoforged.bus.api.Event {

    public static abstract class Init extends ScreenEvent {

        public static class Pre extends Init implements ICancellableEvent {
        }

        public static class Post extends Init {
        }
    }

    public static abstract class Render extends ScreenEvent {

        public static class Pre extends Render implements ICancellableEvent {
        }

        public static class Background extends Render {
        }

        public static class Post extends Render {
        }
    }

    public static class RenderInventoryMobEffects extends ScreenEvent implements ICancellableEvent {
    }

    public static abstract class MouseButtonPressed extends net.neoforged.bus.api.Event {

        public static class Pre extends MouseButtonPressed implements ICancellableEvent {
        }

        public static class Post extends MouseButtonPressed {

            public static enum Result {
                FORCE_HANDLED, DEFAULT, FORCE_UNHANDLED;
            }
        }
    }

    public static abstract class MouseButtonReleased extends net.neoforged.bus.api.Event {

        public static class Pre extends MouseButtonReleased implements ICancellableEvent {
        }

        public static class Post extends MouseButtonReleased {

            public static enum Result {
                FORCE_HANDLED, DEFAULT, FORCE_UNHANDLED;
            }
        }
    }

    public static abstract class MouseDragged extends net.neoforged.bus.api.Event {

        public static class Pre extends MouseDragged implements ICancellableEvent {
        }

        public static class Post extends MouseDragged {
        }
    }

    public static abstract class MouseScrolled extends net.neoforged.bus.api.Event {

        public static class Pre extends MouseScrolled implements ICancellableEvent {
        }

        public static class Post extends MouseScrolled {
        }
    }

    public static abstract class KeyPressed extends net.neoforged.bus.api.Event {

        public static class Pre extends KeyPressed implements ICancellableEvent {
        }

        public static class Post extends KeyPressed implements ICancellableEvent {
        }
    }

    public static abstract class KeyReleased extends net.neoforged.bus.api.Event {

        public static class Pre extends KeyReleased implements ICancellableEvent {
        }

        public static class Post extends KeyReleased implements ICancellableEvent {
        }
    }

    public static abstract class CharacterTyped extends ScreenEvent {

        public static class Pre extends CharacterTyped implements ICancellableEvent {
        }

        public static class Post extends CharacterTyped {
        }
    }

    public static class Opening extends ScreenEvent implements ICancellableEvent {
    }

    public static class Closing extends ScreenEvent {
    }
}
