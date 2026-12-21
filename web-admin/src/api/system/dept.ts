import { del, get, post, put } from '@/utils/request';

/** 部门 */
export interface SysDept {
  deptId: number;
  parentId: number;
  ancestors?: string;
  deptName: string;
  deptCode?: string;
  orderNum: number;
  leader?: string;
  phone?: string;
  email?: string;
  status: number;
  createTime?: string;
  children?: SysDept[];
}

export interface SysDeptSave {
  parentId?: number;
  deptName: string;
  deptCode?: string;
  orderNum?: number;
  leader?: string;
  phone?: string;
  email?: string;
  status?: number;
}

/** 选择器用：仅启用部门 */
export const getDeptTree = () => get<SysDept[]>('/system/dept/tree');

/** 组织架构管理用：含停用部门 */
export const getDeptTreeAll = () => get<SysDept[]>('/system/dept/tree-all');

export const getDeptList = () => get<SysDept[]>('/system/dept/list');

export const createDept = (data: SysDeptSave) => post<number>('/system/dept', data);

export const updateDept = (deptId: number, data: SysDeptSave) =>
  put<void>(`/system/dept/${deptId}`, data);

export const removeDept = (deptId: number) => del<void>(`/system/dept/${deptId}`);
