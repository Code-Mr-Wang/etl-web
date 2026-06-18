import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import {
  clearSession,
  getToken,
  getUser,
  setSession,
} from './authStorage';

interface AuthState {
  /** 当前 token(登录后非空) */
  token: string | null;
  /** 当前用户名 */
  user: string | null;
  /** 是否已登录 */
  isAuthenticated: boolean;
  /** 登录成功后写入 sessionStorage */
  login: (token: string, user: string) => void;
  /** 清除会话(不调用后端 logout 接口) */
  logoutLocal: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  // 初始值从 sessionStorage 读,兼容刷新与旧会话
  const [token, setToken] = useState<string | null>(() => getToken());
  const [user, setUser] = useState<string | null>(() => getUser());

  const login = useCallback((t: string, u: string) => {
    setSession(t, u);
    setToken(t);
    setUser(u);
  }, []);

  const logoutLocal = useCallback(() => {
    clearSession();
    setToken(null);
    setUser(null);
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      token,
      user,
      isAuthenticated: !!token,
      login,
      logoutLocal,
    }),
    [token, user, login, logoutLocal],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth 必须在 <AuthProvider> 内使用');
  }
  return ctx;
}
