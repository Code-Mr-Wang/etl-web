import { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { API } from '../api/client';
import { useAuth } from '../auth/AuthContext';

/**
 * 登录页 —— 从 static/login.js + static/index.html 平移。
 * 挂载时检查已有 token,已登录则跳转 /pipelines。
 */
export default function Login() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login, isAuthenticated } = useAuth();

  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('admin123');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  // 已登录 → 跳设计器(或来源页)
  useEffect(() => {
    if (isAuthenticated) {
      const from = (location.state as { from?: Location })?.from?.pathname;
      navigate(from || '/pipelines', { replace: true });
      return;
    }
    // 未登录但 sessionStorage 里可能有旧 token,尝试恢复
    const token = sessionStorage.getItem('etl_token');
    if (token) {
      API.get<{ authenticated: boolean }>('/api/auth/me')
        .then((r) => {
          if (r.code === 200 && r.data?.authenticated) {
            // token 有效,恢复登录态
            const user = sessionStorage.getItem('etl_user') || '';
            login(token, user);
          } else {
            sessionStorage.removeItem('etl_token');
            sessionStorage.removeItem('etl_user');
          }
        })
        .catch(() => {
          // 网络错误,不清除 token 防止循环跳转
        });
    }
  }, [isAuthenticated, location.state, navigate, login]);

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError('');

    const u = username.trim();
    if (!u) {
      setError('请输入用户名');
      return;
    }
    if (!password) {
      setError('请输入密码');
      return;
    }

    setLoading(true);
    API.post<{ token: string; username: string }>('/api/auth/login', {
      username: u,
      password,
    })
      .then((r) => {
        setLoading(false);
        if (r.code === 200) {
          login(r.data.token, r.data.username);
          // login 会更新 isAuthenticated,useEffect 会自动跳转
        } else {
          setError(r.message || '登录失败，请重试');
        }
      })
      .catch(() => {
        setLoading(false);
        setError('网络错误，无法连接服务器');
      });
  }

  return (
    <div className="login-page">
      <div className="login-root">
        <div className="login-container">
          <div className="login-logo">
            <span className="login-logo-icon">⚡</span>
          </div>
          <h1 className="login-title">ETL Web 平台</h1>
          <p className="login-subtitle">
            可视化编排 · 实时监控 · 插件扩展
          </p>

          <form className="login-form" onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="username">用户名</label>
              <input
                id="username"
                type="text"
                placeholder="请输入用户名"
                value={username}
                autoComplete="username"
                autoFocus
                onInput={(e) =>
                  setUsername((e.target as HTMLInputElement).value)
                }
              />
            </div>
            <div className="form-group">
              <label htmlFor="password">密码</label>
              <input
                id="password"
                type="password"
                placeholder="请输入密码"
                value={password}
                autoComplete="current-password"
                onInput={(e) =>
                  setPassword((e.target as HTMLInputElement).value)
                }
              />
            </div>
            {error && (
              <div className="login-error" style={{ display: 'block' }}>
                {error}
              </div>
            )}
            <button type="submit" className="login-btn" disabled={loading}>
              {loading ? '⏳ 登录中...' : '登 录'}
            </button>
          </form>

          <div className="login-footer">
            <span>ETL Web Platform v3.0</span>
            <span className="login-hint">默认账号: admin / admin123</span>
          </div>
        </div>
      </div>
    </div>
  );
}
