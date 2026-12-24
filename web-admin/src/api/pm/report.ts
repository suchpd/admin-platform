import { del, get, post, put } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

// ===== 周报 =====
export interface WeeklyReport {
  id: number;
  projectId: number;
  userId: number;
  userName?: string;
  projectName?: string;
  weekStart: string;
  weekEnd: string;
  content?: string;
  planContent?: string;
  riskContent?: string;
  status: string;
  approvedBy?: string;
  approvedAt?: string;
  approveComment?: string;
  createTime?: string;
}

export interface WeeklySaveReq {
  projectId: number;
  weekStart: string;
  weekEnd: string;
  content?: string;
  planContent?: string;
  riskContent?: string;
}

export const WEEKLY_STATUS_OPTIONS = [
  { value: 'DRAFT', label: '草稿', color: 'default' },
  { value: 'SUBMITTED', label: '已提交', color: 'processing' },
  { value: 'APPROVED', label: '已通过', color: 'success' },
  { value: 'REJECTED', label: '已驳回', color: 'error' },
];

export const pageWeeklyReports = (params: PageQuery & { projectId?: number; userId?: number; status?: string }) =>
  get<PageResult<WeeklyReport>>('/pm/weekly-reports/page', params);
export const getWeeklyReport = (id: number) => get<WeeklyReport>(`/pm/weekly-reports/${id}`);
export const createWeeklyReport = (data: WeeklySaveReq) => post<number>('/pm/weekly-reports', data);
export const updateWeeklyReport = (id: number, data: WeeklySaveReq) => put<void>(`/pm/weekly-reports/${id}`, data);
export const removeWeeklyReport = (id: number) => del<void>(`/pm/weekly-reports/${id}`);
export const submitWeeklyReport = (id: number) => put<void>(`/pm/weekly-reports/${id}/submit`, {});
export const approveWeeklyReport = (id: number, status: string, comment?: string) =>
  put<void>(`/pm/weekly-reports/${id}/approve`, { status, comment });

// ===== 会议纪要 =====
export interface MeetingMinutes {
  id: number;
  projectId?: number;
  title: string;
  meetingTime?: string;
  location?: string;
  attendees?: string;
  content?: string;
  decisions?: string;
  createTime?: string;
}

export type MinutesSaveReq = Partial<Omit<MeetingMinutes, 'id' | 'createTime'>> & { title: string };

export const pageMinutes = (params: PageQuery & { projectId?: number; keyword?: string }) =>
  get<PageResult<MeetingMinutes>>('/pm/minutes/page', params);
export const getMinutes = (id: number) => get<MeetingMinutes>(`/pm/minutes/${id}`);
export const createMinutes = (data: MinutesSaveReq) => post<number>('/pm/minutes', data);
export const updateMinutes = (id: number, data: MinutesSaveReq) => put<void>(`/pm/minutes/${id}`, data);
export const removeMinutes = (id: number) => del<void>(`/pm/minutes/${id}`);