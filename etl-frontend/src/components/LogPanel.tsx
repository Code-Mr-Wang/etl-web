import { useEffect, useRef } from 'react';
import type { LogLine } from '../types/pipeline';

interface LogPanelProps {
  visible: boolean;
  lines: LogLine[];
  onClear: () => void;
  onClose: () => void;
}

export default function LogPanel({ visible, lines, onClear, onClose }: LogPanelProps) {
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [lines]);

  if (!visible) return null;

  return (
    <div className="log-panel">
      <div className="log-header">
        <span>📋 执行日志 ({lines.length} 条)</span>
        <div style={{ display: 'flex', gap: 8 }}>
          <button
            onClick={onClear}
            style={{
              background: 'none',
              border: 'none',
              color: '#aaa',
              cursor: 'pointer',
              fontSize: 12,
            }}
          >
            清空
          </button>
          <button
            onClick={onClose}
            style={{
              background: 'none',
              border: 'none',
              color: '#aaa',
              cursor: 'pointer',
              fontSize: 14,
            }}
          >
            ✕
          </button>
        </div>
      </div>
      <div className="log-messages">
        {lines.map((l, i) => (
          <div
            key={i}
            className={`log-line log-${(l.level || 'info').toLowerCase()}`}
          >
            [{(l.timestamp || '').substring(11, 23) || ''}]{' '}
            {l.type === 'nodeStatus' ? '● ' : ''}
            {l.message || ''} {l.status || ''}
          </div>
        ))}
        <div ref={bottomRef} />
      </div>
    </div>
  );
}
