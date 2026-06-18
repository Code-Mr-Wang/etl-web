import { useState } from 'react';
import type {
  Plugin,
  ConfigField,
  NodeData,
  RFNode,
} from '../types/pipeline';

interface ConfigPanelProps {
  node: RFNode | null;
  plugins: Plugin[];
  onChange: (updated: RFNode) => void;
  onClose: () => void;
}

export default function ConfigPanel({
  node,
  plugins,
  onChange,
  onClose,
}: ConfigPanelProps) {
  if (!node) return null;

  const nd = node.data as NodeData;
  const [localConfig, setLocalConfig] = useState<Record<string, unknown>>(() => ({
    ...(nd.config || {}),
  }));

  const plugin = plugins.find((p) => p.id === nd.pluginId);
  const fields = plugin?.configSchema?.fields || [];
  const groups = plugin?.configSchema?.groups || [];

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
        <select
          value={val as string}
          onChange={(e) => updateField(field.name, e.target.value)}
        >
          {field.options.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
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
          type="number"
          step={1}
          value={val as number}
          onChange={(e) =>
            updateField(field.name, parseInt(e.target.value, 10) || 0)
          }
          placeholder={field.placeholder || ''}
        />
      );
    }
    if (field.type === 'NUMBER') {
      return (
        <input
          type="number"
          step="any"
          value={val as number}
          onChange={(e) =>
            updateField(field.name, parseFloat(e.target.value) || 0)
          }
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
    // STRING / 默认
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
          <div style={{ fontWeight: 600 }}>
            {plugin?.displayName || '配置'}
          </div>
          <div style={{ fontSize: 11, color: '#999' }}>
            {nd.label || node.id}
          </div>
        </div>
        <button
          onClick={onClose}
          style={{
            background: 'none',
            border: 'none',
            fontSize: 18,
            cursor: 'pointer',
          }}
        >
          ✕
        </button>
      </div>
      <div className="config-body">
        {Object.keys(grouped).map((gname) => (
          <div key={gname} className="field-group">
            <div className="field-group-title">
              {groups.find((g) => g.name === gname)?.label || gname}
            </div>
            {grouped[gname].map((f) => (
              <label key={f.name}>
                {f.label}{' '}
                {f.required && <span style={{ color: 'red' }}>*</span>}
                {renderField(f)}
              </label>
            ))}
          </div>
        ))}
        {fields.length === 0 && (
          <div
            style={{
              color: '#999',
              padding: 20,
              textAlign: 'center',
            }}
          >
            该插件无配置项
          </div>
        )}
      </div>
      <div className="config-footer">
        <button
          onClick={onClose}
          style={{
            padding: '6px 16px',
            border: '1px solid #ccc',
            borderRadius: 6,
            background: '#fff',
            cursor: 'pointer',
          }}
        >
          取消
        </button>
        <button
          onClick={handleSave}
          className="primary"
          style={{
            padding: '6px 16px',
            borderRadius: 6,
            background: '#1976d2',
            color: '#fff',
            border: 'none',
            cursor: 'pointer',
          }}
        >
          确定
        </button>
      </div>
    </div>
  );
}
