import { lazy, type ComponentType, type ReactNode } from 'react';
import * as AntdIcons from '@ant-design/icons';
import type { RouterItem } from '@/types';

/**
 * 页面组件动态加载。
 * <p>Vite 只能在构建期静态分析 import，所以这里用 import.meta.glob 把
 * pages 目录下所有页面登记成懒加载函数，运行时按后端给的 component 字符串匹配。
 * 新增页面只要放在 src/pages 下、路径与菜单 component 字段一致，无需改这里。</p>
 */
const pageModules = import.meta.glob('/src/pages/**/index.tsx');

/** 已解析的组件缓存。lazy 组件每次新建会触发重新挂载，必须复用同一个引用 */
const componentCache = new Map<string, ComponentType>();

export function resolveComponent(component?: string): ComponentType | null {
  if (!component || component === 'Layout') {
    return null;
  }
  const key = `/src/pages/${component}.tsx`;
  const loader = pageModules[key];
  if (!loader) {
    console.warn(`[动态路由] 未找到页面组件：${key}，请检查菜单配置的组件路径`);
    return null;
  }
  if (!componentCache.has(key)) {
    componentCache.set(key, lazy(loader as () => Promise<{ default: ComponentType }>));
  }
  return componentCache.get(key) ?? null;
}

/**
 * 把路由树拍平成可注册的路由列表。
 * <p>目录节点（component = Layout）本身不产生路由，只负责菜单分组，
 * 其子菜单的 path 已经是完整路径，直接挂到根布局下即可。</p>
 */
export function flattenRoutes(items: RouterItem[], result: RouterItem[] = []): RouterItem[] {
  items.forEach((item) => {
    if (item.path && item.component && item.component !== 'Layout') {
      result.push(item);
    }
    if (item.children?.length) {
      flattenRoutes(item.children, result);
    }
  });
  return result;
}

/** 左侧菜单节点，结构对齐 ProLayout 的 route 配置 */
export interface MenuNode {
  path: string;
  name: string;
  icon?: ReactNode;
  routes?: MenuNode[];
}

/** 路由树 → 菜单树。隐藏菜单只是不显示在侧边栏，路由仍然注册 */
export function toMenuData(items: RouterItem[]): MenuNode[] {
  return items
    .filter((item) => !item.meta?.hidden)
    .map((item) => ({
      path: item.path,
      name: item.meta?.title ?? item.name,
      icon: renderIcon(item.meta?.icon),
      routes: item.children?.length ? toMenuData(item.children) : undefined,
    }));
}

/** 后端存的是图标名字符串，这里映射到 antd 图标组件 */
export function renderIcon(name?: string): ReactNode {
  if (!name) {
    return undefined;
  }
  const Icon = (AntdIcons as unknown as Record<string, ComponentType>)[name];
  return Icon ? <Icon /> : undefined;
}
