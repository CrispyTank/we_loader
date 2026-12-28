package net.fabricmc.fabric.api.transfer.v1.storage.base;

/**
 * B2 兼容门面，对应上游 {@code net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount}。
 *
 * <p>不可变记录：同时承载一个资源与对应数量，作为传输 API 的便捷值对象。
 * 上游标注为实验性（{@code @ApiStatus.Experimental}）。</p>
 *
 * <p>BLOCKED-on-real-MC：资源类型 {@code T} 在上游绑定 MC 物品/流体对象，本门面以泛型占位；
 * 记录组件 {@code resource} / {@code amount} 与上游签名一致，纯 JVM 值对象可无头自测。</p>
 *
 * @param resource 资源对象（MC 类型占位为泛型 {@code T}）
 * @param amount   数量（非负）
 * @param <T>      存储资源类型
 */
public record ResourceAmount<T>(T resource, long amount) {
}
