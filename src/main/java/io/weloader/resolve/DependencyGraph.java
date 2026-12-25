package io.weloader.resolve;

import io.weloader.exception.DependencyException;
import io.weloader.mod.ModMetadata;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 依赖图：缺失依赖检查、循环依赖检测、版本范围校验与稳定拓扑排序。
 *
 * <p>排序规则：被依赖者在前；同层无依赖关系时按模组 id 字典序稳定排序。</p>
 */
public final class DependencyGraph {

    private DependencyGraph() {
    }

    /**
     * 解析依赖并返回加载顺序。
     *
     * @param mods 待解析元数据列表
     * @return 拓扑排序后的有序列表
     * @throws DependencyException 缺失依赖、循环依赖或版本不匹配
     */
    public static List<ModMetadata> resolve(List<ModMetadata> mods) {
        Map<String, ModMetadata> byId = new LinkedHashMap<>();
        for (ModMetadata mod : mods) {
            byId.put(mod.getId(), mod);
        }

        checkMissingAndVersions(byId, mods);
        checkCycle(byId, mods);
        return topoSort(byId, mods);
    }

    private static void checkMissingAndVersions(Map<String, ModMetadata> byId, List<ModMetadata> mods) {
        for (ModMetadata mod : mods) {
            for (Map.Entry<String, String> dep : mod.getDepends().entrySet()) {
                String depId = dep.getKey();
                ModMetadata target = byId.get(depId);
                if (target == null) {
                    throw new DependencyException("模组 [" + mod.getId() + "] 依赖缺失: [" + depId + "]，"
                            + "该模组未出现在 mods 目录中");
                }
                if (!satisfies(dep.getValue(), target.getVersion())) {
                    throw new DependencyException("模组 [" + mod.getId() + "] 要求依赖 [" + depId
                            + "] 版本范围 " + dep.getValue() + "，实际版本为 " + target.getVersion());
                }
            }
        }
    }

    private static void checkCycle(Map<String, ModMetadata> byId, List<ModMetadata> mods) {
        Map<String, Integer> color = new HashMap<>(); // 0=未访问 1=访问中 2=完成
        List<String> path = new ArrayList<>();
        for (ModMetadata mod : mods) {
            dfs(byId, mod.getId(), color, path);
        }
    }

    private static void dfs(Map<String, ModMetadata> byId, String id,
                            Map<String, Integer> color, List<String> path) {
        int state = color.getOrDefault(id, 0);
        if (state == 1) {
            int idx = path.indexOf(id);
            List<String> cycle = new ArrayList<>(path.subList(idx, path.size()));
            cycle.add(id);
            throw new DependencyException("检测到循环依赖: " + String.join(" -> ", cycle));
        }
        if (state == 2) {
            return;
        }
        color.put(id, 1);
        path.add(id);
        ModMetadata mod = byId.get(id);
        if (mod != null) {
            for (String dep : mod.getDepends().keySet()) {
                dfs(byId, dep, color, path);
            }
        }
        path.remove(path.size() - 1);
        color.put(id, 2);
    }

    private static List<ModMetadata> topoSort(Map<String, ModMetadata> byId, List<ModMetadata> mods) {
        Map<String, Integer> indegree = new HashMap<>();
        Map<String, Set<String>> dependents = new LinkedHashMap<>();
        for (ModMetadata mod : mods) {
            indegree.put(mod.getId(), mod.getDepends().size());
            for (String dep : mod.getDepends().keySet()) {
                dependents.computeIfAbsent(dep, k -> new LinkedHashSet<>()).add(mod.getId());
            }
        }

        List<ModMetadata> ordered = new ArrayList<>();
        List<ModMetadata> ready = new ArrayList<>();
        for (ModMetadata mod : mods) {
            if (indegree.get(mod.getId()) == 0) {
                ready.add(mod);
            }
        }
        ready.sort(Comparator.comparing(ModMetadata::getId));

        while (!ready.isEmpty()) {
            ModMetadata current = ready.remove(0);
            ordered.add(current);
            Set<String> after = dependents.getOrDefault(current.getId(), new LinkedHashSet<>());
            List<ModMetadata> newly = new ArrayList<>();
            for (String childId : after) {
                int left = indegree.get(childId) - 1;
                indegree.put(childId, left);
                if (left == 0) {
                    newly.add(byId.get(childId));
                }
            }
            newly.sort(Comparator.comparing(ModMetadata::getId));
            ready.addAll(newly);
            ready.sort(Comparator.comparing(ModMetadata::getId));
        }

        if (ordered.size() != mods.size()) {
            throw new DependencyException("拓扑排序未覆盖全部模组，可能存在未检出的依赖环");
        }
        return ordered;
    }

    /**
     * 极简版本范围判定：支持 {@code "*"}（任意）、精确版本、{@code ^主版本} 前缀。
     *
     * @param range   范围串
     * @param version 实际版本
     * @return 满足返回 true
     */
    static boolean satisfies(String range, String version) {
        if (range == null || "*".equals(range) || range.isBlank()) {
            return true;
        }
        if (range.equals(version)) {
            return true;
        }
        if (range.startsWith("^")) {
            String rangeMajor = range.substring(1).split("\\.")[0];
            String actualMajor = version.split("\\.")[0];
            return rangeMajor.equals(actualMajor);
        }
        return false;
    }
}
