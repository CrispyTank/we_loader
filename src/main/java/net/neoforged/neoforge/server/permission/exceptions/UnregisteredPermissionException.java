package net.neoforged.neoforge.server.permission.exceptions;

/**
 * 未注册权限节点异常门面。对应上游 1.20.1
 * {@code net.minecraftforge.server.permission.exceptions.UnregisteredPermissionException}。
 *
 * <p>自研兼容实现：继承链与访问器签名按 1.20.1 上游源码对齐。权限节点类型
 * （{@code PermissionNode<?>}）未在本地建模，以 {@code Object} 占位。</p>
 */
public class UnregisteredPermissionException extends RuntimeException {

    private final Object node;

    /**
     * @param node 未注册的权限节点（占位）
     */
    public UnregisteredPermissionException(Object node) {
        super("Tried to query PermissionNode although it has not been Registered");
        this.node = node;
    }

    /**
     * @return 未注册的权限节点（占位）
     */
    public Object getNode() {
        return node;
    }
}
