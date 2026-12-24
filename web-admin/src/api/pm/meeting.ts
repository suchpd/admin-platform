import { del, get, post, put } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface MeetingRoom {
  id: number;
  name: string;
  capacity?: number;
  building?: string;
  floor?: string;
  openStart?: string;
  openEnd?: string;
  equipments?: string;
  status: string;
  description?: string;
  createTime?: string;
}

export interface RoomSaveReq {
  name: string;
  capacity?: number;
  building?: string;
  floor?: string;
  openStart?: string;
  openEnd?: string;
  equipments?: string;
  status?: string;
  description?: string;
}

export interface MeetingReservation {
  id: number;
  roomId: number;
  roomName?: string;
  userId?: number;
  userName?: string;
  startTime: string;
  endTime: string;
  subject: string;
  attendees?: string;
  remark?: string;
  status: string;
  createTime?: string;
}

export interface ReservationSaveReq {
  roomId: number;
  startTime: string;
  endTime: string;
  subject: string;
  attendees?: string;
  remark?: string;
}

export interface MeetingConfigItem {
  configKey: string;
  configValue: string;
  configName?: string;
  description?: string;
}

export const RESERVATION_STATUS_MAP: Record<string, { label: string; color: string }> = {
  CONFIRMED: { label: '已预约', color: 'processing' },
  IN_PROGRESS: { label: '进行中', color: 'success' },
  COMPLETED: { label: '已完成', color: 'default' },
  CANCELLED: { label: '已取消', color: 'error' },
};

export const pageRooms = (params: PageQuery & { name?: string; status?: string }) =>
  get<PageResult<MeetingRoom>>('/pm/meeting/rooms/page', params);
export const activeRooms = () => get<MeetingRoom[]>('/pm/meeting/rooms/active');
export const getRoom = (id: number) => get<MeetingRoom>(`/pm/meeting/rooms/${id}`);
export const createRoom = (data: RoomSaveReq) => post<number>('/pm/meeting/rooms', data);
export const updateRoom = (id: number, data: RoomSaveReq) => put<void>(`/pm/meeting/rooms/${id}`, data);
export const removeRoom = (id: number) => del<void>(`/pm/meeting/rooms/${id}`);

export const pageReservations = (params: PageQuery & { roomId?: number; userId?: number; status?: string; keyword?: string; dateFrom?: string; dateTo?: string; onlyMine?: boolean }) =>
  get<PageResult<MeetingReservation>>('/pm/meeting/reservations/page', params);
export const getReservation = (id: number) => get<MeetingReservation>(`/pm/meeting/reservations/${id}`);
export const roomSchedule = (roomId: number, date: string) =>
  get<MeetingReservation[]>('/pm/meeting/reservations/schedule', { roomId, date });
export const createReservation = (data: ReservationSaveReq) => post<number>('/pm/meeting/reservations', data);
export const updateReservation = (id: number, data: ReservationSaveReq) => put<void>(`/pm/meeting/reservations/${id}`, data);
export const cancelReservation = (id: number) => put<void>(`/pm/meeting/reservations/${id}/cancel`, {});

export const getMeetingConfig = () => get<MeetingConfigItem[]>('/pm/meeting/config');
export const saveMeetingConfig = (items: MeetingConfigItem[]) => put<void>('/pm/meeting/config', { items });