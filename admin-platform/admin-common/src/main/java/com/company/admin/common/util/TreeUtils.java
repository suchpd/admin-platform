package com.company.admin.common.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 通用树构建工具。菜单树、部门树都走这里，避免各处重复写递归。
 *
 * <pre>{@code
 * List<MenuResp> tree = TreeUtils.build(list,
 *         MenuResp::getMenuId,
 *         MenuResp::getParentId,
 *         MenuResp::getChildren,
 *         MenuResp::setChildren,
 *         0L);
 * }</pre>
 */
public final class TreeUtils {

    private TreeUtils() {
    }

    /**
     * @param nodes          扁平节点集合
     * @param idGetter       节点 ID 取值
     * @param parentIdGetter 父节点 ID 取值
     * @param childrenGetter 子节点集合读取
     * @param childrenSetter 子节点集合写入（首次需要时创建）
     * @param rootParentId   根节点的父 ID，如 0L
     * @return 根节点列表
     */
    public static <T, K> List<T> build(Collection<T> nodes,
                                       Function<T, K> idGetter,
                                       Function<T, K> parentIdGetter,
                                       Function<T, List<T>> childrenGetter,
                                       BiConsumer<T, List<T>> childrenSetter,
                                       K rootParentId) {
        if (nodes == null || nodes.isEmpty()) {
            return new ArrayList<>();
        }
        Map<K, T> idMap = new LinkedHashMap<>(nodes.size());
        for (T node : nodes) {
            idMap.put(idGetter.apply(node), node);
        }

        List<T> roots = new ArrayList<>();
        for (T node : nodes) {
            K parentId = parentIdGetter.apply(node);
            T parent = parentId == null ? null : idMap.get(parentId);
            // 根节点、孤儿节点统一提升为根，避免数据不完整时整棵树丢失
            if (parent == null || Objects.equals(parentId, rootParentId)) {
                roots.add(node);
                continue;
            }
            List<T> children = childrenGetter.apply(parent);
            if (children == null) {
                children = new ArrayList<>();
                childrenSetter.accept(parent, children);
            }
            children.add(node);
        }
        return roots;
    }
}
