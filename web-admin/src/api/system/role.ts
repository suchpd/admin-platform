import { del, get, post, put } from '@/utils/request';
import type { PageResult } from '@/types';

/** 角色 */
export interface SysRole {
  roleId: number;
  roleName: string;
  roleKey: string;
  roleSort: number;
  /** 1 全部 2 自定义 3 本部门 4 本部门及以下 5 仅本人 */
  dataScope: number;
  dataScopeDesc?: string;
  status: number;
  remark?: string;
  createTime?: string;
  menuIds?: number[];
  deptIds?: number[];
}

export interface SysRoleQuery {
  pageNum?: number;
  pageSize?: number;
  roleName?: string;
  roleKey?: string;
  status?: number;
}

export interface SysRoleSave {
  roleName: string;
  roleKey: string;
  roleSort?: number;
  dataScope?: number;
  status?: number;
  remark?: string;
  menuIds?: number[];
  deptIds?: number[];
}

/** 数据范围下拉，与后端 DataScopeType 一一对应 */
export const DATA_SCOPE_OPTIONS = [
  { label: '全部数据', value: 1 },
  { label: '自定义部门', value: 2 },
  { label: '本部门', value: 3 },
  { label: '本部门及以下', value: 4 },
  { label: '仅本人', value: 5 },
];

export const pageRoles = (params: SysRoleQuery) =>
  get<PageResult<SysRole>>('/system/role/page', params);

export const getRole = (roleId: number) => get<SysRole>(`/system/role/${roleId}`);

export const createRole = (data: SysRoleSave) => post<number>('/system/role', data);

export const updateRole = (roleId: number, data: SysRoleSave) =>
  put<void>(`/system/role/${roleId}`, data);

export const removeRoles = (ids: number[]) => del<void>(`/system/role/${ids.join(',')}`);

export const listRoleOptions = () => get<SysRole[]>('/system/role/option-list');

export const assignUserRoles = (userId: number, roleIds: number[]) =>
  put<void>(`/system/user/${userId}/roles`, roleIds);

export const getUserRoleIds = (userId: number) =>
  get<number[]>(`/system/user/${userId}/role-ids`);
