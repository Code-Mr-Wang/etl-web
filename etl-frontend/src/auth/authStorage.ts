/**
 * 认证状态 —— sessionStorage 读写。
 *
 * 保持 etl_token / etl_user 键名与原无构建版本一致,
 * 这样浏览器里已登录的会话在迁移后不会失效。
 */

const TOKEN_KEY = 'etl_token';
const USER_KEY = 'etl_user';

export function getToken(): string | null {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function getUser(): string | null {
  return sessionStorage.getItem(USER_KEY);
}

export function setSession(token: string, user: string): void {
  sessionStorage.setItem(TOKEN_KEY, token);
  sessionStorage.setItem(USER_KEY, user);
}

export function clearSession(): void {
  sessionStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
}
