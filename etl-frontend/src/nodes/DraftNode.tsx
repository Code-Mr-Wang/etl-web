import { Handle, Position } from 'reactflow';
import type { NodeProps } from 'reactflow';

export default function DraftNode({ data }: NodeProps) {
  return (
    <div style={{ padding: '12px 16px', textAlign: 'center', width: 140 }}>
      <div style={{ fontSize: 20, opacity: 0.6 }}>
        {data.icon || '📦'} ?
      </div>
      <div style={{ marginTop: 4, fontSize: 11, color: '#888' }}>
        双击选择插件
      </div>
      {data.source && (
        <Handle type="source" position={Position.Right} />
      )}
      {data.target && (
        <Handle type="target" position={Position.Left} />
      )}
    </div>
  );
}
