import { del, download, get, post, put, upload } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface TrialFeedback {
  id: number;
  feedbackNo: string;
  projectId?: number;
  appName?: string;
  menuName?: string;
  content: string;
  feedbackType: string;
  reporter?: string;
  reportUnit?: string;
  reportTime?: string;
  handleStatus?: string;
  trackStatus: string;
  createTime?: string;
}

export interface FeedbackQuery extends PageQuery {
  keyword?: string;
  feedbackType?: string;
  trackStatus?: string;
  projectId?: number;
  appName?: string;
}

export type FeedbackSaveReq = Partial<Omit<TrialFeedback, 'id' | 'feedbackNo' | 'createTime'>>;

export const TRACK_STATUS_OPTIONS = ['未处理', '处理中', '已完成', '已上线'].map((s) => ({ value: s, label: s }));

export const pageFeedbacks = (params: FeedbackQuery) => get<PageResult<TrialFeedback>>('/pm/feedbacks/page', params);
export const getFeedback = (id: number) => get<TrialFeedback>(`/pm/feedbacks/${id}`);
export const createFeedback = (data: FeedbackSaveReq) => post<number>('/pm/feedbacks', data);
export const updateFeedback = (id: number, data: FeedbackSaveReq) => put<void>(`/pm/feedbacks/${id}`, data);
export const removeFeedback = (id: number) => del<void>(`/pm/feedbacks/${id}`);
export const updateFeedbackTrackStatus = (id: number, trackStatus: string, handleStatus?: string) =>
  put<void>(`/pm/feedbacks/${id}/track-status`, { trackStatus, handleStatus });
export const importFeedbacks = (file: File) => {
  const form = new FormData();
  form.append('file', file);
  return upload<{ success: number; failed: number; errors: string[] }>('/pm/feedbacks/import', form);
};
export const exportFeedbacks = (params: FeedbackQuery) => download('/pm/feedbacks/export', params, '试运行反馈.xlsx');