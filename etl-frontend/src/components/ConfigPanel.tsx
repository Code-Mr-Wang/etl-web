import { useState, useEffect } from 'react';
import type { Plugin, ConfigField, NodeData, RFNode } from '../types/pipeline';
import { DataSourceApi } from '../api/client';
import type { DataSourceEntity } from '../types/datasource';
import { DATA_SOURCE_ICONS, getIconEmoji } from '../types/datasource';

interface ConfigPanelProps {
  node: RFNode | null;
  plugins: Plugin[];
  onChange: (updated: RFNode) => void;
  onClose: () => void;
}

export default function ConfigPanel({ node, plugins, onChange, onClose }: ConfigPanelProps) {
  if (!node) return null;

  const nd = node.data as NodeData;
  const [localConfig, setLocalConfig] = useState<Record<string, unknown>>(() => ({
    ...(nd.config || {}),
  }));

  const [localIcon, setLocalIcon] = useState(nd.icon || '🔌');
  const [localDescription, setLocalDescription] = useState(nd.description || '');

  // 数据源相关
  const [dataSources, setDataSources] = useState<DataSourceEntity[]>([]);
  const [selectedDsId, setSelectedDsId] = useState<number | null>(null);
  const [loadingDs, setLoadingDs] = useState(false);

  const plugin = plugins.find((p) => p.id === nd.pluginId);
  const fields = plugin?.configSchema?.fields || [];
  const groups = plugin?.configSchema?.groups || [];

  // 加载匹配插件类型的数据源
  useEffect(() => {
    if (!nd.pluginId) return;
    setLoadingDs(true);
    DataSourceApi.findByPluginId(nd.pluginId)
      .then((res) => {
        if (res.code === 200) setDataSources(res.data || []);
      })
      .catch(() => {})
      .finally(() => setLoadingDs(false));
  }, [nd.pluginId]);

  // 按 group 分组
  const grouped: Record<string, ConfigField[]> = {};
  fields.forEach((f) => {
    const g = f.group || 'basic';
    if (!grouped[g]) grouped[g] = [];
    grouped[g].push(f);
  });

  function updateField(name: string, value: unknown) {
    setLocalConfig((prev) => ({ ...prev, [name]: value }));
  }

  /** 选择数据源后自动填充配置 */
  function handleSelectDataSource(dsId: string) {
    const id = Number(dsId);
    setSelectedDsId(id);
    const ds = dataSources.find((d) => d.id === id);
    if (!ds) return;
    const newConfig: Record<string, unknown> = { ...localConfig };
    if (ds.host) newConfig['host'] = ds.host;
    if (ds.port) newConfig['port'] = ds.port;
    if (ds.databaseName) newConfig['database'] = ds.databaseName;
    if (ds.username) newConfig['username'] = ds.username;
    if (ds.password) newConfig['password'] = ds.password;
    // 尝试按字段名智能匹配
    if (ds.host) newConfig['url'] = `jdbc:dm://${ds.host}:${ds.port || '5236'}`;
    setLocalConfig(newConfig);
    if (ds.icon) setLocalIcon(getIconEmoji(ds.icon));
    if (ds.description) setLocalDescription(ds.description);
  }

  function handleSave() {
    if (!node) return;
    onChange({
      id: node.id,
      type: node.type,
      position: node.position,
      className: node.className,
      data: {
        ...nd,
        config: localConfig,
        icon: localIcon,
        description: localDescription,
      },
    });
    onClose();
  }

  /** 渲染单个配置字段 */
  function renderField(field: ConfigField) {
    const val =
      localConfig[field.name] !== undefined
        ? localConfig[field.name]
        : field.defaultValue !== undefined
          ? field.defaultValue
          : '';

    if (field.type === 'ENUM' && field.options) {
      return (
        <select value={val as string} onChange={(e) => updateField(field.name, e.target.value)}>
          {field.options.map((o) => (
            <option key={o.value} value={o.value}>{o.label}</option>
          ))}
        </select>
      );
    }
    if (field.type === 'BOOLEAN') {
      return (
        <input
          type="checkbox"
          checked={val === true || val === 'true'}
          onChange={(e) => updateField(field.name, e.target.checked)}
        />
      );
    }
    if (field.type === 'INTEGER') {
      return (
        <input
          type="number" step={1}
          value={val as number}
          onChange={(e) => updateField(field.name, parseInt(e.target.value, 10) || 0)}
          placeholder={field.placeholder || ''}
        />
      );
    }
    if (field.type === 'NUMBER') {
      return (
        <input
          type="number" step="any"
          value={val as number}
          onChange={(e) => updateField(field.name, parseFloat(e.target.value) || 0)}
          placeholder={field.placeholder || ''}
        />
      );
    }
    if (field.type === 'TEXT_AREA') {
      return (
        <textarea
          rows={3}
          value={val as string}
          onChange={(e) => updateField(field.name, e.target.value)}
          placeholder={field.placeholder || ''}
        />
      );
    }
    if (field.type === 'PASSWORD') {
      return (
        <input
          type="password"
          value={val as string}
          onChange={(e) => updateField(field.name, e.target.value)}
          placeholder={field.placeholder || ''}
        />
      );
    }
    return (
      <input
        type="text"
        value={val as string}
        onChange={(e) => updateField(field.name, e.target.value)}
        placeholder={field.placeholder || ''}
      />
    );
  }

  return (
    <div className="config-drawer">
      <div className="config-header">
        <div>
          <div style={{ fontWeight: 600 }}>{plugin?.displayName || '配置'}</div>
          <div style={{ fontSize: 11, color: '#999' }}>{nd.label || node.id}</div>
        </div>
        <button onClick={onClose} style={{ background: 'none', border: 'none', fontSize: 18, cursor: 'pointer' }}>✕</button>
      </div>

      <div className="config-body">
        {/* ── 数据源选择 ── */}
        {dataSources.length > 0 && (
          <div className="field-group">
            <div className="field-group-title">📂 选择数据源</div>
            <label>
              已保存的数据源
              <select value={selectedDsId ?? ''} onChange={(e) => handleSelectDataSource(e.target.value)}>
                <option value="">-- 手动配置 --</option>
                {dataSources.map((ds) => (
                  <option key={ds.id} value={ds.id}>
                    {getIconEmoji(ds.icon)} {ds.name}
                  </option>
                ))}
              </select>
            </label>
            {loadingDs && <div style={{ fontSize: 11, color: '#999', marginTop: 4 }}>加载中…</div>}
          </div>
        )}

        {/* ── 节点图标 ── */}
        <div className="field-group">
          <div className="field-group-title">🎨 节点外观</div>
          <label>
            图标
            <div className="icon-picker" style={{ marginTop: 4 }}>
              {DATA_SOURCE_ICONS.map((icon) => (
                <button
                  key={icon.key}
                  type="button"
                  className={`icon-option ${localIcon === icon.emoji ? 'selected' : ''}`}
                  onClick={() => setLocalIcon(icon.emoji)}
                  title={icon.label}
                >
                  {icon.emoji}
                </button>
              ))}
            </div>
          </label>
          <label>
            描述
            <input
              type="text"
              value={localDescription}
              onChange={(e) => setLocalDescription(e.target.value)}
              placeholder="节点的简要描述"
            />
          </label>
        </div>

        {/* ── 插件配置字段 ── */}
        {Object.keys(grouped).map((gname) => (
          <div key={gname} className="field-group">
            <div className="field-group-title">
              {groups.find((g) => g.name === gname)?.label || gname}
            </div>
            {grouped[gname].map((f) => (
              <label key={f.name}>
                {f.label} {f.required && <span style={{ color: 'red' }}>*</span>}
                {renderField(f)}
              </label>
            ))}
          </div>
        ))}

        {fields.length === 0 && (
          <div style={{ color: '#999', padding: 20, textAlign: 'center' }}>
            该插件无配置项
          </div>
        )}
      </div>

      <div className="config-footer">
        <button onClick={onClose} className="btn">取消</button>
        <button onClick={handleSave} className="btn btn-primary">确定</button>
      </div>
    </div>
  );
}
