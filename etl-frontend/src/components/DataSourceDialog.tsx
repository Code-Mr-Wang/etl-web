import { useState, useEffect } from 'react';
import type { DataSourceEntity } from '../types/datasource';
import { DATA_SOURCE_ICONS } from '../types/datasource';
import { API } from '../api/client';
import type { Plugin } from '../types/pipeline';

interface Props {
  open: boolean;
  dataSource?: DataSourceEntity | null; // null=新建, 非null=编辑
  onClose: () => void;
  onSaved: (entity: DataSourceEntity) => void;
}

const emptyForm = (): Partial<DataSourceEntity> => ({
  name: '',
  pluginId: '',
  host: '',
  port: '',
  databaseName: '',
  username: '',
  password: '',
  icon: 'database',
  description: '',
});

export default function DataSourceDialog({ open, dataSource, onClose, onSaved }: Props) {
  const [form, setForm] = useState<Partial<DataSourceEntity>>(emptyForm());
  const [plugins, setPlugins] = useState<Plugin[]>([]);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const isEdit = !!dataSource;

  // 加载插件列表（用于选择类型）
  useEffect(() => {
    if (!open) return;
    API.get<Plugin[]>('/api/plugins').then((res) => {
      if (res.code === 200) setPlugins(res.data || []);
    });
  }, [open]);

  // 编辑时填充表单
  useEffect(() => {
    if (open) {
      setForm(dataSource ? { ...dataSource } : emptyForm());
      setError('');
    }
  }, [open, dataSource]);

  const handleChange = (field: string, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!form.name?.trim()) {
      setError('请输入数据源名称');
      return;
    }
    if (!form.pluginId) {
      setError('请选择数据源类型');
      return;
    }

    setSaving(true);
    setError('');
    try {
      const url = isEdit ? `/api/datasources/${dataSource.id}` : '/api/datasources';
      const method = isEdit ? API.put<DataSourceEntity> : API.post<DataSourceEntity>;
      const res = await method(url, form);
      if (res.code === 200) {
        onSaved(res.data);
        onClose();
      } else {
        setError(res.message || '保存失败');
      }
    } catch {
      setError('保存失败，请检查网络');
    } finally {
      setSaving(false);
    }
  };

  if (!open) return null;

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-box datasource-modal" onClick={(e) => e.stopPropagation()}>
        <h3>{isEdit ? '✏️ 编辑数据源' : '➕ 新建数据源'}</h3>
        <form onSubmit={handleSubmit} className="ds-form">
          <div className="ds-form-grid">
            {/* 名称 */}
            <div className="form-group">
              <label>名称 *</label>
              <input value={form.name || ''} onChange={(e) => handleChange('name', e.target.value)} placeholder="如：生产达梦库" />
            </div>

            {/* 类型 */}
            <div className="form-group">
              <label>类型 *</label>
              <select value={form.pluginId || ''} onChange={(e) => handleChange('pluginId', e.target.value)}>
                <option value="">-- 请选择 --</option>
                {plugins.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.displayName || p.id} ({p.role})
                  </option>
                ))}
              </select>
            </div>

            {/* 图标 */}
            <div className="form-group">
              <label>图标</label>
              <div className="icon-picker">
                {DATA_SOURCE_ICONS.map((icon) => (
                  <button
                    key={icon.key}
                    type="button"
                    className={`icon-option ${form.icon === icon.key ? 'selected' : ''}`}
                    onClick={() => handleChange('icon', icon.key)}
                    title={icon.label}
                  >
                    {icon.emoji}
                  </button>
                ))}
              </div>
            </div>

            {/* 描述 */}
            <div className="form-group">
              <label>描述</label>
              <input value={form.description || ''} onChange={(e) => handleChange('description', e.target.value)} placeholder="简要描述该数据源…" />
            </div>

            {/* 主机 */}
            <div className="form-group">
              <label>主机地址</label>
              <input value={form.host || ''} onChange={(e) => handleChange('host', e.target.value)} placeholder="localhost" />
            </div>

            {/* 端口 */}
            <div className="form-group">
              <label>端口</label>
              <input value={form.port || ''} onChange={(e) => handleChange('port', e.target.value)} placeholder="5236" />
            </div>

            {/* 数据库名 */}
            <div className="form-group">
              <label>数据库名</label>
              <input value={form.databaseName || ''} onChange={(e) => handleChange('databaseName', e.target.value)} placeholder="数据库名/服务名" />
            </div>

            {/* 用户名 */}
            <div className="form-group">
              <label>用户名</label>
              <input value={form.username || ''} onChange={(e) => handleChange('username', e.target.value)} placeholder="用户名" />
            </div>

            {/* 密码 */}
            <div className="form-group">
              <label>{isEdit ? '密码（留空不修改）' : '密码'}</label>
              <input type="password" value={form.password || ''} onChange={(e) => handleChange('password', e.target.value)} placeholder={isEdit ? '留空保持原密码' : '密码'} />
            </div>
          </div>

          {error && <div className="form-error">{error}</div>}

          <div className="modal-actions">
            <button type="button" className="btn" onClick={onClose}>取消</button>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? '保存中…' : '保存'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
