import { del, get, post, put } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface SysTeam {
  id: number;
  name: string;
  leaderId?: number;
  leaderName?: string;
  description?: string;
  memberCount?: number;
  createTime?: string;
}

export interface TeamMember {
  id: number;
  teamId: number;
  userId: number;
  role: string;
  username?: string;
  nickname?: string;
  deptName?: string;
}

export interface TeamSaveReq {
  name: string;
  leaderId?: number;
  description?: string;
}

export const pageTeams = (params: PageQuery & { name?: string }) =>
  get<PageResult<SysTeam>>('/system/team/page', params);
export const allTeams = () => get<SysTeam[]>('/system/team/all');
export const createTeam = (data: TeamSaveReq) => post<number>('/system/team', data);
export const updateTeam = (id: number, data: TeamSaveReq) => put<void>(`/system/team/${id}`, data);
export const removeTeam = (id: number) => del<void>(`/system/team/${id}`);
export const listTeamMembers = (id: number) => get<TeamMember[]>(`/system/team/${id}/members`);
export const addTeamMembers = (id: number, data: { userIds: number[]; role?: string }) =>
  post<void>(`/system/team/${id}/members`, data);
export const changeTeamMemberRole = (id: number, userId: number, role: string) =>
  put<void>(`/system/team/${id}/members/${userId}/role`, { role });
export const removeTeamMember = (id: number, userId: number) => del<void>(`/system/team/${id}/members/${userId}`);