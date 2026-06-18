import { useAuth } from '../auth/AuthContext';
import { API } from '../api/client';

interface ToolbarProps {
  pipelineId: string | null;
  onNew: () => void;
  onSave: () => void;
  onExecute: () => void;
  onValidate: () => void;
  executing: boolean;
}

export default function Toolbar({
  pipelineId,
  onNew,
  onSave,
  onExecute,
  onValidate,
  executing,
}: ToolbarProps) {
  const { user, logoutLocal } = useAuth();

  function handleLogout() {
    const token = sessionStorage.getItem('etl_token');
    logoutLocal();
    if (token) {
      API.post('/api/auth/logout').finally(() => {
        // AuthContext 的 logoutLocal 已清会话,此处只调后端使其失效
      });
    }
  }

  return (
    <div className="toolbar">
      <button onClick={onNew}>📄 新建</button>
      <button onClick={onSave}>💾 保存</button>
      <div className="toolbar-sep" />
      <button onClick={onValidate}>🔍 校验</button>
      <button className="primary" onClick={onExecute} disabled={executing}>
        {executing ? '⏳ 执行中...' : '▶ 执行'}
      </button>
      <div style={{ flex: 1 }} />
      <span style={{ fontSize: 12, color: '#999' }}>
        {pipelineId
          ? '流程: ' + pipelineId.substring(0, 8) + '...'
          : '未保存'}
      </span>
      {/* 用户信息 & 退出(替代原 setInterval 命令式注入) */}
      <div className="auth-bar">
        👤 {user || '未知用户'}
        <button className="logout-btn" onClick={handleLogout}>
          退出
        </button>
      </div>
    </div>
  );
}
