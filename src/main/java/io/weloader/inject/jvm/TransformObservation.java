package io.weloader.inject.jvm;

/**
 * 字节码转换留痕记录（探针用，只读快照）。
 *
 * @param internalName 目标类 internal name（命中目标时记录）
 * @param beforeLength 转换前字节长度
 * @param afterLength  转换后字节长度
 * @param modified     是否实际改写字节
 * @param timestampMs  记录时间戳（毫秒）
 */
public record TransformObservation(String internalName, int beforeLength, int afterLength,
                                     boolean modified, long timestampMs) {
}
