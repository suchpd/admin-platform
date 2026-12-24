import { get } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface DashboardTask {
  id: number;
  projectId: number;
  title: string;
  priority: string;
  status: string;
  dueDate?: string;
  assigneeId?: number;
  assigneeName?: string;
  completedAt?: string;
  progressUpdatedAt?: string;
}

export interface DashboardActivity {
  id: number;
  userName?: string;
  action: string;
  detail?: string;
  taskId?: number;
  taskTitle?: string;
  createTime?: string;
}

export interface DashboardOverview {
  today: string;
  weekStart: string;
  weekEnd: string;
  projectCount: number;
  activeProjectCount: number;
  projectStatusCounts: Array<{ status: string; count: number }>;
  isTeamLeader: boolean;
  teamMemberCount: number;
  scopeUserCount: number;
  pendingFeedbackCount: number;
  myPendingTaskCount: number;
  scopeCompletedThisWeek: number;
  teamLoad: Array<{ userId: number; nickname: string; todo: number; inProgress: number; done: number }>;
  myTasks: { rows: DashboardTask[]; total: number };
  recentActivities: DashboardActivity[];
}

export const dashboardOverview = () => get<DashboardOverview>('/pm/dashboard/overview');
export const dashboardMyTasks = (params: PageQuery) => get<PageResult<DashboardTask>>('/pm/dashboard/my-tasks', params);
export const dashboardCompletedTasks = (params: PageQuery & { start?: string; end?: string }) =>
  get<PageResult<DashboardTask>>('/pm/dashboard/completed-tasks', params);
export const dashboardActivities = (limit = 20) => get<DashboardActivity[]>('/pm/dashboard/activities', { limit });
export const dashboardTeamLoad = () => get<DashboardOverview['teamLoad']>('/pm/dashboard/team-load');