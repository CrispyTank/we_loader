package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.IModBusEvent;

import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * 模组生命周期事件基类。对应上游
 * {@code net.neoforged.fml.event.lifecycle.ModLifecycleEvent}。
 *
 * <p>自研兼容实现：在模组私有总线派发；IMC 读取链路待真实 MC 链路复核。</p>
 */
public abstract class ModLifecycleEvent extends Event implements IModBusEvent {

    private final ModContainer container;

    /**
     * @param container 所属模组容器
     */
    public ModLifecycleEvent(ModContainer container) {
        this.container = container;
    }

    /**
     * @return 所属模组容器
     */
    public ModContainer getContainer() {
        return container;
    }

    /**
     * @return 本模组全部待处理 IMC 消息
     */
    public Stream<InterModComms.IMCMessage> getIMCStream() {
        return InterModComms.getMessages(container == null ? null : container.getModId());
    }

    /**
     * @param methodFilter 方法名谓词
     * @return 匹配的待处理 IMC 消息
     */
    public Stream<InterModComms.IMCMessage> getIMCStream(Predicate<String> methodFilter) {
        return InterModComms.getMessages(container == null ? null : container.getModId(), methodFilter);
    }
}
