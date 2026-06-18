import { clearSession, getToken } from '../auth/authStorage';
import type { ApiResponse } from '../types/pipeline';

/** 请求选项 */
interface ReqOpts {
  method?: string;
  headers?: Record<string, string>;
  body?: string;
}

/**
 * 自动携带 Bearer token 的 fetch 封装。
 * 401 响应:清除会话并跳转登录页(行为与原 app.js 一致)。
 */
export function apiFetch<T = unknown>(url: string, opts: ReqOpts = {}): Promise<T> {
  opts.headers = opts.headers || {};
  const token = getToken();
  if (token) opts.headers['Authorization'] = 'Bearer ' + token;

  return fetch(url, opts as RequestInit).then((r) => {
    if (r.status === 401) {
      clearSession();
      // 跳到 SPA 根(登录页)
      if (location.pathname !== '/') {
        location.href = '/';
      }
      throw new Error('未登录或会话已过期');
    }
    // 后端统一返回 JSON(ApiResponse),直接解析
    return r.json() as Promise<T>;
  });
}

/** API 方法集合:URL 用相对路径,开发期由 Vite proxy、生产期同源直连 */
export const API = {
  get<T = unknown>(url: string): Promise<ApiResponse<T>> {
    return apiFetch<ApiResponse<T>>(url);
  },
  post<T = unknown>(url: string, body?: unknown): Promise<ApiResponse<T>> {
    return apiFetch<ApiResponse<T>>(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body ?? {}),
    });
  },
  put<T = unknown>(url: string, body?: unknown): Promise<ApiResponse<T>> {
    return apiFetch<ApiResponse<T>>(url, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body ?? {}),
    });
  },
  del<T = unknown>(url: string): Promise<ApiResponse<T>> {
    return apiFetch<ApiResponse<T>>(url, { method: 'DELETE' });
  },
};
