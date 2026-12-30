package io.weloader.core.compat.mixin;

import io.weloader.exception.ModParseException;

/**
 * Mixin 注入点位置（最小子集）。
 *
 * <p>仅覆盖与既有 weave 钩子可直接对应的两种位置：</p>
 * <ul>
 *   <li>{@link #HEAD}：目标方法体入口，对应 weave {@code HookKind.HEAD}；</li>
 *   <li>{@link #RETURN}：目标方法返回点，对应 weave {@code HookKind.RETURN_MODIFY}。</li>
 * </ul>
 *
 * <p>其余 Mixin 注入点（INVOKE / FIELD / NEW 等）在本子集内不建模，
 * 真实注入点在真实 MC 方法内的定位属 BLOCKED-on-real-MC 边界。</p>
 */
public enum InjectPoint {

    /** 目标方法体入口。 */
    HEAD,

    /** 目标方法返回点。 */
    RETURN;

    /**
     * 解析注入点描述串。
     *
     * @param value 描述串（大小写不敏感，允许 {@code HEAD}/{@code RETURN}）
     * @return 对应枚举
     * @throws ModParseException 描述串为空或为未知注入点
     */
    public static InjectPoint fromString(String value) {
        if (value == null) {
            throw new ModParseException("注入点(at)描述串为空");
        }
        switch (value.trim().toUpperCase()) {
            case "HEAD":
                return HEAD;
            case "RETURN":
                return RETURN;
            default:
                throw new ModParseException("未知注入点(at): \"" + value.trim()
                        + "\"；本子集仅支持 HEAD / RETURN");
        }
    }
}
