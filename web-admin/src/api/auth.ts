import { get, post } from '@/utils/request';
import type { LoginUserInfo, RouterItem } from '@/types';

export interface LoginParams {
  username: string;
  password: string;
}

export interface LoginResult {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: LoginUserInfo;
}

export const login = (data: LoginParams) => post<LoginResult>('/auth/login', data);

export const logout = () => post<void>('/auth/logout');

/** 刷新访问令牌。刷新令牌走请求体而不是 URL，避免落进访问日志 */
export const refreshAccessToken = (refreshToken: string) =>
  post<LoginResult>('/auth/refresh', { refreshToken });

export const getInfo = () => get<LoginUserInfo>('/auth/info');

export const getRouters = () => get<RouterItem[]>('/auth/routers');
