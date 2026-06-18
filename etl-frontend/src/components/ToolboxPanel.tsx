import type { NodeRole } from '../types/pipeline';

interface Skeleton {
  role: NodeRole;
  icon: string;
  label: string;
  desc: string;
  cls: string;
}

const SKELETONS: Skeleton[] = [
  { role: 'SOURCE', icon: '📦', label: '数据源', desc: '0入1出', cls: 'source' },
  { role: 'PROCESSOR', icon: '⚙️', label: '处理器', desc: '1~N入1出', cls: 'processor' },
  { role: 'SINK', icon: '📤', label: '输出源', desc: '1入0出', cls: 'sink' },
];

export default function ToolboxPanel() {
  function handleDragStart(e: React.DragEvent, role: string) {
    e.dataTransfer.setData('application/etl-role', role);
    e.dataTransfer.effectAllowed = 'copy';
  }

  return (
    <div className="toolbox-panel">
      <div className="toolbox-title">🔧 元件库</div>
      {SKELETONS.map((s) => (
        <div
          key={s.role}
          className={`toolbox-item ${s.cls}`}
          draggable
          onDragStart={(e) => handleDragStart(e, s.role)}
        >
          <div className="color-strip" />
          <span style={{ fontSize: 18 }}>{s.icon}</span>
          <div>
            <div style={{ fontWeight: 600 }}>{s.label}</div>
            <div style={{ fontSize: 10, color: '#999' }}>{s.desc}</div>
          </div>
        </div>
      ))}
    </div>
  );
}
