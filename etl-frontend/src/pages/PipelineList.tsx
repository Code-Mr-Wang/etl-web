import { useEffect, useState, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { API } from '../api/client';
import Toast from '../components/Toast';

/** 流程摘要（后端 toBriefConfig） */
interface PipelineBrief {
  pipelineId: string;
  name: string;
  description: string;
  createdAt: string;
  updatedAt: string;
}

/** 分页响应 */
interface PageData {
  content: PipelineBrief[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export default function PipelineList() {
  const navigate = useNavigate();
  const [data, setData] = useState<PageData | null>(null);
  const [keyword, setKeyword] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [toast, setToast] = useState<{ msg: string; type: 'success' | 'error' | 'info' } | null>(null);

  const fetchList = useCallback(async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams({ page: String(page), size: '20' });
      if (keyword.trim()) params.set('keyword', keyword.trim());
      const res = await API.get<PageData>(`/api/pipelines?${params}`);
      if (res.code === 200) {
        setData(res.data);
      }
    } catch {
      // handled by apiFetch
    } finally {
      setLoading(false);
    }
  }, [keyword, page]);

  useEffect(() => {
    fetchList();
  }, [fetchList]);

  const handleDelete = async (pipelineId: string) => {
    if (!confirm('确定删除此流程？')) return;
    try {
      const res = await API.del(`/api/pipelines/${pipelineId}`);
      if (res.code === 200) {
        setToast({ msg: '删除成功', type: 'success' });
        fetchList();
      }
    } catch {
      setToast({ msg: '删除失败', type: 'error' });
    }
  };

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(0);
    fetchList();
  };

  return (
    <div className="page-container">
      <div className="page-header">
        <h2>📋 流程列表</h2>
        <button className="btn btn-primary" onClick={() => navigate('/designer')}>
          ＋ 新建流程
        </button>
      </div>

      <form className="search-bar" onSubmit={handleSearch}>
        <input
          type="text"
          placeholder="搜索流程名称…"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
        />
        <button type="submit" className="btn">🔍 搜索</button>
      </form>

      <div className="card-grid">
        {loading && <div className="loading-hint">加载中…</div>}

        {data?.content.length === 0 && !loading && (
          <div className="empty-hint">
            <p>暂无流程</p>
            <button className="btn btn-primary" onClick={() => navigate('/designer')}>
              创建第一个流程
            </button>
          </div>
        )}

        {data?.content.map((p) => (
          <div key={p.pipelineId} className="card">
            <div className="card-body" onClick={() => navigate(`/designer/${p.pipelineId}`)}>
              <h3 className="card-title">{p.name || '未命名流程'}</h3>
              <p className="card-desc">{p.description || '暂无描述'}</p>
              <div className="card-meta">
                <span>创建: {p.createdAt?.slice(0, 16).replace('T', ' ')}</span>
                <span>更新: {p.updatedAt?.slice(0, 16).replace('T', ' ')}</span>
              </div>
            </div>
            <div className="card-actions">
              <button className="btn btn-sm" onClick={() => navigate(`/designer/${p.pipelineId}`)}>
                ✏️ 编辑
              </button>
              <button className="btn btn-sm btn-danger" onClick={() => handleDelete(p.pipelineId)}>
                🗑️ 删除
              </button>
            </div>
          </div>
        ))}
      </div>

      {data && data.totalPages > 1 && (
        <div className="pagination">
          <button
            className="btn btn-sm"
            disabled={page <= 0}
            onClick={() => setPage((p) => p - 1)}
          >
            ‹ 上一页
          </button>
          <span className="page-info">
            第 {data.number + 1} / {data.totalPages} 页（共 {data.totalElements} 条）
          </span>
          <button
            className="btn btn-sm"
            disabled={page >= data.totalPages - 1}
            onClick={() => setPage((p) => p + 1)}
          >
            下一页 ›
          </button>
        </div>
      )}

      {toast && <Toast toast={toast.msg} type={toast.type} onDone={() => setToast(null)} />}
    </div>
  );
}
