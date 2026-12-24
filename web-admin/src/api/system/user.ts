import { del, get, post, put } from '@/utils/request';
import type { PageResult } from '@/types';

export interface SysUser {
  userId: number;
  username: string;
  nickname: string;
  deptId?: number;
  deptName?: string;
  phone?: string;
  email?: string;
  sex?: number;
  status: number;
  createTime?: string;
}

export interface SysUserOption {
  userId: number;
  username: string;
  nickname: string;
  deptId?: number;
}

export interface SysUserQuery {
  pageNum?: number;
  pageSize?: number;
  username?: string;
  nickname?: string;
  deptId?: number;
  status?: number;
}

export interface SysUserCreate {
  username: string;
  nickname: string;
  password: string;
  deptId?: number;
  phone?: string;
  email?: string;
  status?: number;
  roleIds?: number[];
  remark?: string;
}

export const pageUsers = (params: SysUserQuery) =>
  get<PageResult<SysUser>>('/system/user/page', params);

export const createUser = (data: SysUserCreate) => post<number>('/system/user', data);

export const updateUser = (userId: number, data: Partial<SysUserCreate>) =>
  put<void>(`/system/user/${userId}`, data);

export const removeUsers = (ids: number[]) => del<void>(`/system/user/${ids.join(',')}`);

export const changeUserStatus = (userId: number, status: number) =>
  put<void>(`/system/user/${userId}/status`, { status });

export const resetUserPassword = (userId: number, password: string) =>
  post<void>(`/system/user/${userId}/reset-password`, { password });

export const changeOwnPassword = (oldPassword: string, newPassword: string) =>
  put<void>('/system/user/password', { oldPassword, newPassword });

export const userOptions = (keyword?: string) =>
  get<SysUserOption[]>('/system/user/options', keyword ? { keyword } : undefined);