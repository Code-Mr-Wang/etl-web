import { useEffect, useState } from 'react';
import { API } from '../api/client';
import type { Plugin, NodeRole } from '../types/pipeline';

const ROLE_ICONS: Record<string, string> = {
  SOURCE: '📦',
  PROCESSOR: '⚙️',
  SINK: '📤',
};

const ROLE_LABELS: Record<string, string> = {
  SOURCE: '数据源',
  PROCESSOR: '处理器',
  SINK: '输出源',
};

interface PluginPickerProps {
  role: NodeRole;
  onSelect: (plugin: Plugin) => void;
  onClose: () => void;
}

export default function PluginPicker({ role, onSelect, onClose }: PluginPickerProps) {
  const [plugins, setPlugins] = useState<Plugin[]>([]);
  const [search, setSearch] = useState('');

  useEffect(() => {
    API.get<Plugin[]>('/api/plugins/' + role).then((r) => {
      if (r.code === 200) setPlugins(r.data || []);
    }).catch(() => setPlugins([]));
  }, [role]);

  const q = search.toLowerCase();
  const filtered = plugins.filter(
    (p) =>
      !q ||
      (p.displayName || '').toLowerCase().includes(q) ||
      (p.id || '').toLowerCase().includes(q),
  );

  return (
    <div
      className="modal-overlay"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="modal-box">
        <h3>选择{ROLE_LABELS[role] || role}</h3>
        <input
          className="modal-search"
          placeholder="搜索插件..."
          value={search}
          onInput={(e) => setSearch((e.target as HTMLInputElement).value)}
        />
        <div className="plugin-grid">
          {filtered.map((p) => (
            <div key={p.id} className="plugin-card" onClick={() => onSelect(p)}>
              <div className="icon">{ROLE_ICONS[role] || '🔌'}</div>
              <div className="name">{p.displayName || p.id}</div>
              <div className="desc">{(p.description || '').substring(0, 24)}</div>
            </div>
          ))}
          {filtered.length === 0 && (
            <div
              style={{
                gridColumn: '1 / -1',
                textAlign: 'center',
                color: '#999',
                padding: 20,
              }}
            >
              无匹配插件
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
