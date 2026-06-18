import { Handle, Position } from 'reactflow';
import type { NodeProps } from 'reactflow';
import type { NodeData, NodeRole } from '../types/pipeline';

export default function PinnedNode({ data }: NodeProps) {
  const nd = data as NodeData;

  const statusText =
    nd.execStatus === 'RUNNING'
      ? '⏳运行中'
      : nd.execStatus === 'COMPLETED'
        ? '✅'
        : nd.execStatus === 'FAILED'
          ? '❌'
          : '';

  const showSource = nd.source || nd.role === 'SOURCE' || nd.role === 'PROCESSOR';
  const showTarget = nd.target || nd.role === 'SINK' || nd.role === 'PROCESSOR';

  return (
    <div
      style={{
        padding: '10px 14px',
        textAlign: 'center',
        width: 150,
        color: '#fff',
      }}
    >
      <div style={{ fontSize: 16, fontWeight: 600 }}>
        {nd.icon || '🔌'} {nd.label || ''}
      </div>
      {nd.description && (
        <div style={{ fontSize: 9, opacity: 0.7, marginTop: 2, lineHeight: 1.3 }}>
          {nd.description}
        </div>
      )}
      <div style={{ fontSize: 10, opacity: 0.8, marginTop: 2 }}>
        {nd.role || ''}
      </div>
      <div
        className={`status-badge status-${nd.execStatus || 'PENDING'}`}
        style={{ fontSize: 10, marginTop: 2 }}
      >
        {statusText}
      </div>
      {showSource && (
        <Handle
          type="source"
          position={Position.Right}
          style={{ background: '#fff', border: '2px solid currentColor' }}
        />
      )}
      {showTarget && (
        <Handle
          type="target"
          position={Position.Left}
          style={{ background: '#fff', border: '2px solid currentColor' }}
        />
      )}
    </div>
  );
}
