import { useEffect, useState, useCallback } from 'react';
import { DataSourceApi } from '../api/client';
import DataSourceDialog from '../components/DataSourceDialog';
import Toast from '../components/Toast';
import type { DataSourceEntity } from '../types/datasource';
import { getIconEmoji } from '../types/datasource';

export default function DataSources() {
  const [list, setList] = useState<DataSourceEntity[]>([]);
  const [keyword, setKeyword] = useState('');
  const [loading, setLoading] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<DataSourceEntity | null>(null);
  const [toast, setToast] = useState<{ msg: string; type: 'success' | 'error' | 'info' } | null>(null);

  const fetchList = useCallback(async () => {
    setLoading(true);
    try {
      const res = await DataSourceApi.list(keyword || undefined);
      if (res.code === 200) {
        setList(res.data.content || []);
      }
    } catch {
      // handled
    } finally {
      setLoading(false);
    }
  }, [keyword]);

  useEffect(() => {
    fetchList();
  }, [fetchList]);

  const handleNew = () => {
    setEditing(null);
    setDialogOpen(true);
  };

  const handleEdit = (ds: DataSourceEntity) => {
    setEditing(ds);
    setDialogOpen(true);
  };

  const handleDelete = async (id: number) => {
    if (!confirm('确定删除此数据源？')) return;
    try {
      const res = await DataSourceApi.delete(id);
      if (res.code === 200) {
        setToast({ msg: '数据源已删除', type: 'success' });
        fetchList();
      }
    } catch {
      setToast({ msg: '删除失败', type: 'error' });
    }
  };

  const handleSaved = () => {
    setToast({ msg: '保存成功', type: 'success' });
    fetchList();
  };

  return (
    <div className="page-container">
      <div className="page-header">
        <h2>🗄️ 数据源管理</h2>
        <button className="btn btn-primary" onClick={handleNew}>
          ＋ 新建数据源
        </button>
      </div>

      <div className="search-bar">
        <input
          type="text"
          placeholder="搜索数据源名称…"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          onKeyDown={(e) => e.key === 'Enter' && fetchList()}
        />
        <button className="btn" onClick={fetchList}>🔍 搜索</button>
      </div>

      <div className="ds-list">
        {loading && <div className="loading-hint">加载中…</div>}

        {!loading && list.length === 0 && (
          <div className="empty-hint">
            <p>暂无数据源</p>
            <button className="btn btn-primary" onClick={handleNew}>
              创建第一个数据源
            </button>
          </div>
        )}

        {list.map((ds) => (
          <div key={ds.id} className="ds-card">
            <div className="ds-card-icon">{getIconEmoji(ds.icon)}</div>
            <div className="ds-card-body">
              <h3>{ds.name}</h3>
              <p className="ds-card-type">{ds.pluginId}</p>
              {ds.description && <p className="ds-card-desc">{ds.description}</p>}
              <div className="ds-card-meta">
                {ds.host && <span>📍 {ds.host}{ds.port ? `:${ds.port}` : ''}</span>}
                {ds.databaseName && <span>🗄️ {ds.databaseName}</span>}
                {ds.username && <span>👤 {ds.username}</span>}
                <span>🕐 {ds.updatedAt?.slice(0, 10)}</span>
              </div>
            </div>
            <div className="ds-card-actions">
              <button className="btn btn-sm" onClick={() => handleEdit(ds)}>✏️ 编辑</button>
              <button className="btn btn-sm btn-danger" onClick={() => ds.id && handleDelete(ds.id)}>🗑️ 删除</button>
            </div>
          </div>
        ))}
      </div>

      <DataSourceDialog
        open={dialogOpen}
        dataSource={editing}
        onClose={() => setDialogOpen(false)}
        onSaved={handleSaved}
      />

      {toast && <Toast toast={toast.msg} type={toast.type} onDone={() => setToast(null)} />}
    </div>
  );
}
