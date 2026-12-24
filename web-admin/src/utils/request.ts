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
  async (response) => {
    // 文件流（下载/导出）直接返回响应，由调用方处理 Blob
    if (response.config.responseType === 'blob') {
      const contentType = String(response.headers['content-type'] ?? '');
      if (contentType.includes('application/json')) {
        // 后端以 Blob 形式返回了 JSON 错误体
        const text = await (response.data as Blob).text();
        try {
          const err = JSON.parse(text) as ApiResult;
          if (err.code === 40101) {
            handleUnauthorized();
          } else {
            message.error(err.msg || '导出失败');
          }
          return Promise.reject(new Error(err.msg));
        } catch {
          message.error('导出失败');
          return Promise.reject(new Error('导出失败'));
        }
      }
      return response;
    }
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

/** 文件上传（multipart/form-data） */
export const upload = <T>(url: string, formData: FormData, params?: object): Promise<T> =>
  request<T>({ url, method: 'POST', data: formData, params });

/** 文件下载/导出：解析 Content-Disposition 并触发浏览器保存 */
export async function download(url: string, params?: object, fallbackName = 'download'): Promise<void> {
  const response = await service.get(url, { params, responseType: 'blob', timeout: 60000 });
  const blob = response.data as Blob;
  const disposition = String(response.headers['content-disposition'] ?? '');
  let name = fallbackName;
  const matched = /filename\*=UTF-8''([^;]+)/i.exec(disposition);
  if (matched?.[1]) {
    try {
      name = decodeURIComponent(matched[1]);
    } catch {
      // 保留默认文件名
    }
  }
  const link = document.createElement('a');
  const objectUrl = URL.createObjectURL(blob);
  link.href = objectUrl;
  link.download = name;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(objectUrl);
}

export default service;
