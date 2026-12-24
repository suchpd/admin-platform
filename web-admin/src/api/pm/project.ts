import { del, get, post, put } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface PmProject {
  id: number;
  name: string;
  code: string;
  description?: string;
  startDate?: string;
  endDate?: string;
  status: string;
  managerId?: number;
  managerName?: string;
  progress?: number;
  totalTasks?: number;
  completedTasks?: number;
  totalHours?: number;
  completedHours?: number;
  createTime?: string;
}

export interface ProjectSaveReq {
  name: string;
  code: string;
  description?: string;
  startDate?: string;
  endDate?: string;
  status?: string;
  managerId?: number;
}

export interface ProjectMember {
  id: number;
  projectId: number;
  userId: number;
  role: string;
  joinedAt?: string;
  username?: string;
  nickname?: string;
}

export interface Milestone {
  id: number;
  projectId: number;
  name: string;
  description?: string;
  plannedDate?: string;
  actualDate?: string;
  status: string;
  weight?: number;
  progress?: number;
  totalTasks?: number;
  completedTasks?: number;
  sortOrder?: number;
  createTime?: string;
}

export interface ProjectModule {
  id: number;
  projectId: number;
  parentId: number;
  name: string;
  level: number;
  phase?: string;
  description?: string;
  sortOrder?: number;
  progress?: number;
  totalTasks?: number;
  completedTasks?: number;
  totalHours?: number;
  completedHours?: number;
  children?: ProjectModule[];
}

export interface ProjectStats {
  project: PmProject;
  taskStatusCounts: Record<string, number>;
}

export const pageProjects = (params: PageQuery & { name?: string; code?: string; status?: string; managerId?: number }) =>
  get<PageResult<PmProject>>('/pm/projects/page', params);
export const allProjects = () => get<PmProject[]>('/pm/projects/all');
export const getProject = (id: number) => get<PmProject>(`/pm/projects/${id}`);
export const createProject = (data: ProjectSaveReq) => post<number>('/pm/projects', data);
export const updateProject = (id: number, data: ProjectSaveReq) => put<void>(`/pm/projects/${id}`, data);
export const removeProject = (id: number) => del<void>(`/pm/projects/${id}`);
export const getProjectStats = (id: number) => get<ProjectStats>(`/pm/projects/${id}/stats`);

export const listProjectMembers = (id: number) => get<ProjectMember[]>(`/pm/projects/${id}/members`);
export const addProjectMembers = (id: number, data: { userIds: number[]; role?: string }) =>
  post<void>(`/pm/projects/${id}/members`, data);
export const changeProjectMemberRole = (id: number, userId: number, role: string) =>
  put<void>(`/pm/projects/${id}/members/${userId}/role`, { role });
export const removeProjectMember = (id: number, userId: number) => del<void>(`/pm/projects/${id}/members/${userId}`);

export const listMilestones = (projectId: number) => get<Milestone[]>('/pm/milestones', { projectId });
export const createMilestone = (data: Partial<Milestone>) => post<number>('/pm/milestones', data);
export const updateMilestone = (id: number, data: Partial<Milestone>) => put<void>(`/pm/milestones/${id}`, data);
export const deleteMilestone = (id: number) => del<void>(`/pm/milestones/${id}`);

export const moduleTree = (projectId: number) => get<ProjectModule[]>('/pm/modules/tree', { projectId });
export const moduleLeaves = (projectId: number) => get<ProjectModule[]>('/pm/modules/leaves', { projectId });
export const canAddChild = (id: number) => get<boolean>(`/pm/modules/${id}/can-add-child`);
export const createModule = (data: Partial<ProjectModule>) => post<number>('/pm/modules', data);
export const updateModule = (id: number, data: Partial<ProjectModule>) => put<void>(`/pm/modules/${id}`, data);
export const moveModule = (id: number, data: { newParentId: number; sortOrder?: number }) =>
  post<void>(`/pm/modules/${id}/move`, data);
export const deleteModule = (id: number) => del<void>(`/pm/modules/${id}`);
export const refreshProjectStats = (projectId: number) =>
  post<void>(`/pm/modules/projects/${projectId}/refresh-stats`);