import { del, get, post, put } from '@/utils/request';

/** 菜单 / 功能权限 */
export interface SysMenu {
  menuId: number;
  menuName: string;
  parentId: number;
  orderNum: number;
  path?: string;
  component?: string;
  /** M 目录 / C 菜单 / F 按钮 */
  menuType: 'M' | 'C' | 'F';
  visible: number;
  status: number;
  perms?: string;
  icon?: string;
  children?: SysMenu[];
}

export interface SysMenuSave {
  parentId?: number;
  menuName: string;
  orderNum?: number;
  path?: string;
  component?: string;
  menuType: 'M' | 'C' | 'F';
  visible?: number;
  status?: number;
  perms?: string;
  icon?: string;
}

export const MENU_TYPE_OPTIONS = [
  { label: '目录', value: 'M' },
  { label: '菜单', value: 'C' },
  { label: '按钮', value: 'F' },
];

/** 菜单树（含按钮），角色分配权限用 */
export const getMenuTree = () => get<SysMenu[]>('/system/menu/tree');

/** 扁平菜单列表，菜单管理表格用 */
export const getMenuList = () => get<SysMenu[]>('/system/menu/list');

export const createMenu = (data: SysMenuSave) => post<number>('/system/menu', data);

export const updateMenu = (menuId: number, data: SysMenuSave) =>
  put<void>(`/system/menu/${menuId}`, data);

export const removeMenu = (menuId: number) => del<void>(`/system/menu/${menuId}`);
