import { del, get, put } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface PmNotification {
  id: number;
  userId: number;
  title: string;
  content?: string;
  type?: string;
  bizType?: string;
  bizId?: number;
  isRead: number;
  createTime?: string;
}

export const pageNotifications = (params: PageQuery & { isRead?: number; type?: string }) =>
  get<PageResult<PmNotification>>('/pm/notifications/page', params);
export const unreadNotificationCount = () => get<number>('/pm/notifications/unread-count');
export const readNotification = (id: number) => put<void>(`/pm/notifications/${id}/read`, {});
export const readAllNotifications = () => put<void>('/pm/notifications/read-all', {});
export const deleteNotification = (id: number) => del<void>(`/pm/notifications/${id}`);