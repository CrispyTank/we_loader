package net.neoforged.neoforge.server.permission.events;

import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.registries.ResourceLocation;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * 权限信息收集事件门面。对应上游 1.20.1
 * {@code net.minecraftforge.server.permission.events.PermissionGatherEvent}。
 *
 * <p>自研兼容实现：事件层级与方法签名按 1.20.1 上游源码对齐，属全局游戏总线事件。
 * 权限处理器工厂、权限节点等 MC 权限层对象以 {@code Object} 占位，真实注册链路
 * BLOCKED-on-real-MC。</p>
 */
public class PermissionGatherEvent extends Event {

    /**
     * 权限处理器收集事件。
     */
    public static class Handler extends PermissionGatherEvent {

        private final Map<ResourceLocation, Object> availableHandlers = new HashMap<>();

        /**
         * @return 已登记的权限处理器工厂表（工厂类型 IPermissionHandlerFactory 占位）
         */
        public Map<ResourceLocation, Object> getAvailablePermissionHandlerFactories() {
            return java.util.Collections.unmodifiableMap(availableHandlers);
        }

        /**
         * 登记权限处理器工厂。
         *
         * @param identifier   处理器标识
         * @param handlerFactory 处理器工厂（占位）
         */
        public void addPermissionHandler(ResourceLocation identifier, Object handlerFactory) {
            if (this.availableHandlers.containsKey(identifier)) {
                throw new IllegalArgumentException("Attempted to overwrite permission handler " + identifier);
            }
            this.availableHandlers.put(identifier, handlerFactory);
        }
    }

    /**
     * 权限节点收集事件。
     */
    public static class Nodes extends PermissionGatherEvent {

        private final java.util.Set<Object> nodes = new java.util.HashSet<>();

        /**
         * @return 已登记权限节点集合（PermissionNode 占位）
         */
        public Collection<Object> getNodes() {
            return java.util.Collections.unmodifiableCollection(nodes);
        }

        /**
         * 登记权限节点（可变参数）。
         *
         * @param nodes 权限节点数组（占位）
         */
        public void addNodes(Object... nodes) {
            for (Object node : nodes) {
                this.nodes.add(node);
            }
        }

        /**
         * 登记权限节点（可迭代）。
         *
         * @param nodes 权限节点集合（占位）
         */
        public void addNodes(Iterable<Object> nodes) {
            nodes.forEach(this.nodes::add);
        }
    }
}
