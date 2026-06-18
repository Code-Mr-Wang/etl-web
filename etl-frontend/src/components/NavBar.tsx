import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const NAV_ITEMS = [
  { path: '/pipelines', label: '流程列表', icon: '📋' },
  { path: '/datasources', label: '数据源', icon: '🗄️' },
  { path: '/designer', label: '设计器', icon: '🔧' },
];

export default function NavBar() {
  const location = useLocation();
  const navigate = useNavigate();
  const { user, logoutLocal } = useAuth();
  const isAuth = !!user;

  // 登录页不显示导航
  if (location.pathname === '/login') return null;

  const handleLogout = () => {
    logoutLocal();
    navigate('/login');
  };

  return (
    <nav className="navbar">
      <div className="navbar-brand">
        <span className="navbar-logo">⚡</span>
        <span className="navbar-title">ETL Web</span>
      </div>

      <div className="navbar-links">
        {NAV_ITEMS.map((item) => (
          <Link
            key={item.path}
            to={item.path}
            className={`navbar-link ${location.pathname.startsWith(item.path) ? 'active' : ''}`}
          >
            <span>{item.icon}</span>
            <span>{item.label}</span>
          </Link>
        ))}
      </div>

      <div className="navbar-right">
        {isAuth ? (
          <div className="navbar-user">
            <span className="navbar-username">👤 {user}</span>
            <button className="navbar-logout-btn" onClick={handleLogout}>
              退出
            </button>
          </div>
        ) : (
          <Link to="/login" className="navbar-login-btn">
            登录
          </Link>
        )}
      </div>
    </nav>
  );
}
