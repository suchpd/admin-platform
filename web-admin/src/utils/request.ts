import axios, { AxiosError, type AxiosRequestConfig } from 'axios';
import { message } from 'antd';
import type { ApiResult } from '@/types';
import { clearTokens, getAccessToken } from './auth';

const BASE_URL = import.meta.env.VITE_API_BASE ?? '/api';

const service = axios.create({
  baseURL: BASE_URL,
  timeout: 15000,
});

service.interceptors.request.use((config) => {
  const token = getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

/** 401 只处理一次，避免并发请求弹多个提示 */
let redirecting = false;

function handleUnauthorized(): void {
  clearTokens();
  if (!redirecting && window.location.pathname !== '/login') {
    redirecting = true;
    message.warning('登录已过期，请重新登录');
    window.location.href = '/login';
  }
}

service.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResult;
    if (body.code === 200) {
      return response;
    }
    if (body.code === 40101) {
      handleUnauthorized();
      return Promise.reject(new Error(body.msg));
    }
    message.error(body.msg || '请求失败');
    return Promise.reject(new Error(body.msg));
  },
  (error: AxiosError<ApiResult>) => {
    const status = error.response?.status;
    if (status === 401) {
      handleUnauthorized();
      return Promise.reject(error);
    }
    const msg =
      error.response?.data?.msg ||
      (error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络异常，请检查后端服务');
    message.error(msg);
    return Promise.reject(error);
  },
);

/** 统一请求入口，直接返回业务数据 */
export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await service.request<ApiResult<T>>(config);
  return response.data.data;
}

export const get = <T>(url: string, params?: object): Promise<T> =>
  request<T>({ url, method: 'GET', params });

export const post = <T>(url: string, data?: object, params?: object): Promise<T> =>
  request<T>({ url, method: 'POST', data, params });

export const put = <T>(url: string, data?: object): Promise<T> =>
  request<T>({ url, method: 'PUT', data });

export const del = <T>(url: string): Promise<T> => request<T>({ url, method: 'DELETE' });

export default service;
