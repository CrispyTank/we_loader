package net.neoforged.bus.api;

import java.util.function.Consumer;

/**
 * 事件总线门面。对应上游 {@code net.neoforged.bus.api.IEventBus}（bus 8.0.5）。
 *
 * <p>自研兼容实现：按事件类型注册 {@link Consumer} 监听并按类型（含子类/超类型匹配）派发；
 * 优先级排序、{@link SubscribeEvent} 方法扫描在本层实现。取消判定只用于内部派发
 * （是否继续把已取消事件分发给对应监听），不再经 {@link #post} 返回 boolean。</p>
 */
public interface IEventBus {

    /**
     * 注册实例对象 / Class / {@link java.lang.reflect.Method} 上标注
     * {@link SubscribeEvent} 的监听方法。
     *
     * <dl>
     *   <dt>对象实例</dt><dd>扫描非 static 标注方法；</dd>
     *   <dt>{@link Class}</dt><dd>扫描 static 标注方法；</dd>
     *   <dt>{@link java.lang.reflect.Method}</dt><dd>期望为 static 标注方法，单参为 Event 子类。</dd>
     * </dl>
     *
     * @param target 订阅者实例、Class 或 Method
     */
    void register(Object target);

    /**
     * 注销此前注册的对象 / Class / Method / Consumer 监听。
     *
     * @param object 要注销的订阅者或监听函数
     */
    void unregister(Object object);

    /**
     * 添加默认优先级 NORMAL、不接收已取消事件的监听（事件类型由消费函数泛型推断）。
     *
     * @param consumer 回调
     * @param <T>      事件类型
     */
    <T extends Event> void addListener(Consumer<T> consumer);

    /**
     * 添加默认优先级 NORMAL、不接收已取消事件的监听，显式指定事件类型。
     *
     * @param eventType 事件类型
     * @param consumer  回调
     * @param <T>       事件类型
     */
    <T extends Event> void addListener(Class<T> eventType, Consumer<T> consumer);

    /**
     * 添加指定优先级、不接收已取消事件的监听（事件类型由消费函数泛型推断）。
     *
     * @param priority 派发优先级
     * @param consumer 回调
     * @param <T>      事件类型
     */
    <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer);

    /**
     * 添加指定优先级、不接收已取消事件的监听，显式指定事件类型。
     *
     * @param priority  派发优先级
     * @param eventType 事件类型
     * @param consumer  回调
     * @param <T>       事件类型
     */
    <T extends Event> void addListener(EventPriority priority, Class<T> eventType, Consumer<T> consumer);

    /**
     * 添加指定优先级、可选择接收已取消事件的监听（事件类型由消费函数泛型推断）。
     *
     * @param priority         派发优先级
     * @param receiveCanceled   是否接收已取消事件
     * @param consumer         回调
     * @param <T>              事件类型
     */
    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer);

    /**
     * 添加指定优先级、可选择接收已取消事件的监听，显式指定事件类型。
     *
     * @param priority         派发优先级
     * @param receiveCanceled   是否接收已取消事件
     * @param eventType        事件类型
     * @param consumer         回调
     * @param <T>              事件类型
     */
    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled,
                                       Class<T> eventType, Consumer<T> consumer);

    /**
     * 添加默认优先级 NORMAL、可选择接收已取消事件的监听（事件类型由消费函数泛型推断）。
     *
     * @param receiveCanceled 是否接收已取消事件
     * @param consumer        回调
     * @param <T>             事件类型
     */
    <T extends Event> void addListener(boolean receiveCanceled, Consumer<T> consumer);

    /**
     * 添加默认优先级 NORMAL、可选择接收已取消事件的监听，显式指定事件类型。
     *
     * @param receiveCanceled 是否接收已取消事件
     * @param eventType       事件类型
     * @param consumer        回调
     * @param <T>             事件类型
     */
    <T extends Event> void addListener(boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer);

    /**
     * 派发事件到匹配监听。
     *
     * @param event 事件实例
     * @param <T>   事件类型
     * @return 传入的事件本身（与上游一致，不再回传取消 boolean）
     */
    <T extends Event> T post(T event);

    /**
     * 仅派发到指定优先级阶段的监听（分阶段派发）。
     *
     * @param phase 优先级阶段
     * @param event 事件实例
     * @param <T>   事件类型
     * @return 传入的事件本身
     */
    <T extends Event> T post(EventPriority phase, T event);

    /**
     * 启动总线（若构建时处于关闭状态），使其能够派发事件。
     */
    void start();
}
