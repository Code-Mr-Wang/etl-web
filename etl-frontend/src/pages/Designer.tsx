import { useCallback, useEffect, useRef, useState } from 'react';
import { useParams } from 'react-router-dom';
import {
  ReactFlow,
  ReactFlowProvider,
  Controls,
  Background,
  MiniMap,
  addEdge,
  useNodesState,
  useEdgesState,
  type Connection,
  type NodeChange,
  type EdgeChange,
  type NodeTypes,
  type Node,
  type Edge,
} from 'reactflow';
import type { DragEvent } from 'react';

import Toolbar from '../components/Toolbar';
import ToolboxPanel from '../components/ToolboxPanel';
import PluginPicker from '../components/PluginPicker';
import ConfigPanel from '../components/ConfigPanel';
import LogPanel from '../components/LogPanel';
import Toast from '../components/Toast';
import DraftNode from '../nodes/DraftNode';
import PinnedNode from '../nodes/PinnedNode';
import { useExecutionSocket } from '../hooks/useExecutionSocket';
import { API } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import type {
  RFNode,
  RFEdge,
  NodeRole,
  Plugin,
  PipelineSaveBody,
  PipelineSaveResult,
  ValidationResult,
  ExecutionResult,
  ExecutionMessage,
  LogLine,
} from '../types/pipeline';

/* ── 自定义节点类型注册 ── */
const nodeTypes: NodeTypes = {
  draft: DraftNode,
  pinned: PinnedNode,
};

/* ── 角色→图标/Handle 配置 ── */
const ROLE_META: Record<
  string,
  { icon: string; source: boolean; target: boolean }
> = {
  SOURCE: { icon: '📦', source: true, target: false },
  PROCESSOR: { icon: '⚙️', source: true, target: true },
  SINK: { icon: '📤', source: false, target: true },
};

const STYLE_MAP: Record<string, string> = {
  SOURCE: 'node-source',
  PROCESSOR: 'node-processor',
  SINK: 'node-sink',
};

export default function Designer() {
  const { user } = useAuth();
  const { pipelineId: urlPipelineId } = useParams<{ pipelineId: string }>();

  /* ── ReactFlow 状态 ── */
  const [nodes, setNodes, onNodesChange] = useNodesState([]);
  const [edges, setEdges, onEdgesChange] = useEdgesState([]);

  /* ── 业务状态 ── */
  const [pipelineId, setPipelineId] = useState<string | null>(null);
  const [pipelineName] = useState('未命名流程');
  const [plugins, setPlugins] = useState<Plugin[]>([]);
  const [picker, setPicker] = useState<{ role: NodeRole; nodeId: string } | null>(
    null,
  );
  const [configNode, setConfigNode] = useState<RFNode | null>(null);
  const [logLines, setLogLines] = useState<LogLine[]>([]);
  const [showLog, setShowLog] = useState(false);
  const [executing, setExecuting] = useState(false);

  /* ── Toast ── */
  const [toast, setToast] = useState<string | null>(null);
  const toastType = useRef<'info' | 'success' | 'error'>('info');
  function showToast(msg: string, type: 'info' | 'success' | 'error' = 'info') {
    toastType.current = type;
    setToast(msg);
  }

  const idCounter = useRef(0);
  const reactFlowWrapper = useRef<HTMLDivElement>(null);

  /* ── 加载插件列表 ── */
  useEffect(() => {
    API.get<Plugin[]>('/api/plugins')
      .then((r) => {
        if (r.code === 200) setPlugins(r.data || []);
      })
      .catch(() => {});
  }, []);

  /* ── 加载已有流程 ── */
  useEffect(() => {
    if (!urlPipelineId) return;
    API.get<{
      pipelineId: string;
      name: string;
      nodes: Array<{
        id: string;
        pluginId: string | null;
        displayName: string;
        role: NodeRole;
        draft: boolean;
        config: Record<string, unknown>;
        x: number;
        y: number;
      }>;
      edges: Array<{ id: string; source: string; target: string; label: string }>;
    }>('/api/pipelines/' + urlPipelineId)
      .then((r) => {
        if (r.code !== 200) return;
        const data = r.data;
        setPipelineId(data.pipelineId);
        // 还原节点
        const loadedNodes: Node[] = (data.nodes || []).map((n) => {
          const cfg = n.config || {};
          const icon = (cfg['_icon'] as string) || undefined;
          const description = (cfg['_description'] as string) || undefined;
          // 移除私有字段
          if (cfg['_icon']) delete cfg['_icon'];
          if (cfg['_description']) delete cfg['_description'];
          const role = n.role;
          const meta = ROLE_META[role] || { icon: '❓', source: false, target: false };
          return {
            id: n.id,
            type: n.draft ? 'draft' : 'pinned',
            position: { x: n.x, y: n.y },
            data: {
              role,
              pluginId: n.pluginId || undefined,
              label: n.displayName,
              icon: icon || meta.icon,
              description,
              source: meta.source,
              target: meta.target,
              config: cfg,
              execStatus: 'PENDING' as const,
            },
            className: n.draft ? 'node-draft' : (STYLE_MAP[role] || 'node-processor'),
          } satisfies Node;
        });
        // 还原边
        const loadedEdges: Edge[] = (data.edges || []).map((e) => ({
          id: e.id,
          source: e.source,
          target: e.target,
          label: e.label,
          animated: true,
          style: { stroke: '#555', strokeWidth: 2 },
        }));
        setNodes(loadedNodes);
        setEdges(loadedEdges);
        // 更新计数器
        const maxId = loadedNodes.reduce((max, n) => {
          const num = parseInt(n.id.replace('node-', ''), 10);
          return isNaN(num) ? max : Math.max(max, num);
        }, 0);
        idCounter.current = maxId;
      })
      .catch(() => {});
  }, [urlPipelineId, setNodes, setEdges]);

  /* ── 拖放 ── */
  function onDragOver(e: DragEvent) {
    e.preventDefault();
    e.dataTransfer.dropEffect = 'copy';
  }

  function onDrop(e: DragEvent) {
    e.preventDefault();
    const role = e.dataTransfer.getData('application/etl-role') as NodeRole;
    if (!role) return;

    const bounds = reactFlowWrapper.current
      ? reactFlowWrapper.current.getBoundingClientRect()
      : { left: 0, top: 0, width: 800, height: 600 };
    // 拖拽位置限制在画布可视区域内
    const x = Math.max(0, Math.min(
      e.clientX - bounds.left - 70,
      bounds.width - 180,
    ));
    const y = Math.max(0, Math.min(
      e.clientY - bounds.top - 30,
      bounds.height - 100,
    ));

    const id = 'node-' + ++idCounter.current;
    const meta = ROLE_META[role] || { icon: '❓', source: false, target: false };

    setNodes((nds) =>
      nds.concat([
        {
          id,
          type: 'draft',
          position: { x, y },
          data: {
            role,
            icon: meta.icon,
            source: meta.source,
            target: meta.target,
            label: role,
          },
          className: 'node-draft',
        },
      ]),
    );
  }

  /* ── 连线 ── */
  function onConnect(params: Connection) {
    setEdges((eds) =>
      addEdge(
        {
          ...params,
          animated: true,
          style: { stroke: '#555', strokeWidth: 2 },
        },
        eds,
      ),
    );
  }

  /* ── 双击节点 ── */
  function onNodeDoubleClick(_e: React.MouseEvent, node: Node) {
    const nd = node.data as RFNode['data'];
    if (nd.role && !nd.pluginId) {
      setPicker({ role: nd.role as NodeRole, nodeId: node.id });
    } else if (nd.pluginId) {
      setConfigNode(node as unknown as RFNode);
    }
  }

  /* ── 选择插件后定型 ── */
  function handlePluginSelect(plugin: Plugin) {
    if (!picker) return;
    setNodes((nds) =>
      nds.map((n) => {
        if (n.id !== picker.nodeId) return n;
        const role = picker.role;
        return {
          ...n,
          type: 'pinned',
          className: STYLE_MAP[role] || 'node-processor',
          data: {
            ...n.data,
            pluginId: plugin.id,
            label: plugin.displayName || plugin.id,
            icon: ROLE_META[role]?.icon || '🔌',
            config: {},
            role,
            execStatus: 'PENDING',
          },
        };
      }),
    );
    setPicker(null);
  }

  /* ── 新建 ── */
  function handleNew() {
    setNodes([]);
    setEdges([]);
    setPipelineId(null);
    idCounter.current = 0;
  }

  /* ── 保存 ── */
  function handleSave() {
    const body: PipelineSaveBody = {
      pipelineId: pipelineId || undefined,
      name: pipelineName,
      description: '',
      nodes: nodes.map((n) => {
        const nd = n.data as RFNode['data'];
        const config: Record<string, unknown> = { ...(nd.config || {}) };
        // 将图标和描述也持久化到 config 中
        if (nd.icon) config['_icon'] = nd.icon;
        if (nd.description) config['_description'] = nd.description;
        return {
          id: n.id,
          pluginId: nd.pluginId || null,
          displayName: nd.label || '',
          role: (nd.role as NodeRole) || ('' as NodeRole),
          draft: !nd.pluginId,
          config,
          x: n.position.x,
          y: n.position.y,
        };
      }),
      edges: edges.map((e) => ({
        id: e.id,
        source: e.source,
        target: e.target,
        label: String(e.label ?? ''),
      })),
    };

    const req = pipelineId
      ? API.put<PipelineSaveResult>('/api/pipelines/' + pipelineId, body)
      : API.post<PipelineSaveResult>('/api/pipelines', body);

    req
      .then((r) => {
        if (r.code === 200) {
          setPipelineId(r.data.pipelineId);
          showToast('保存成功', 'success');
        } else {
          showToast(r.message || '保存失败', 'error');
        }
      })
      .catch((e) => showToast('保存失败: ' + e.message, 'error'));
  }

  /* ── 校验 ── */
  function handleValidate() {
    if (!pipelineId) {
      showToast('请先保存流程', 'info');
      return;
    }
    API.post<ValidationResult>('/api/pipelines/' + pipelineId + '/validate')
      .then((r) => {
        if (r.code === 200) {
          const v = r.data;
          if (v.valid) showToast('✅ 校验通过', 'success');
          else showToast('❌ ' + (v.errors || []).join('; '), 'error');
        } else showToast(r.message || '校验失败', 'error');
      })
      .catch(() => showToast('校验异常', 'error'));
  }

  /* ── 执行 + WebSocket ── */
  function handleOnMessage(msg: ExecutionMessage) {
    addLog(
      msg.level || 'INFO',
      msg.message || '',
      msg.type,
      msg.status || '',
    );
    if (msg.type === 'nodeStatus') {
      setNodes((nds) =>
        nds.map((n) => {
          if (n.id !== msg.nodeId) return n;
          let cls = (n.className || '') + ' ';
          if (msg.status === 'RUNNING') cls += 'node-running';
          else if (msg.status === 'COMPLETED') cls += 'node-success';
          else if (msg.status === 'FAILED') cls += 'node-failed';
          return {
            ...n,
            className: cls,
            data: {
              ...n.data,
              execStatus: msg.status,
            },
          };
        }),
      );
      if (msg.status === 'COMPLETED' || msg.status === 'FAILED') {
        setExecuting(false);
      }
    }
  }

  const { connect: connectWs } = useExecutionSocket({
    onMessage: handleOnMessage,
    onClose: () => {
      setExecuting(false);
      addLog('INFO', 'WebSocket 已断开');
    },
    onError: () => {
      setExecuting(false);
      addLog('ERROR', 'WebSocket 连接失败');
    },
  });

  function handleExecute() {
    if (!pipelineId) {
      showToast('请先保存流程', 'info');
      return;
    }
    setLogLines([]);
    setShowLog(true);
    setExecuting(true);

    API.post<ExecutionResult>('/api/pipelines/' + pipelineId + '/execute')
      .then((r) => {
        if (r.code === 200) {
          const execId = r.data.executionId;
          addLog('INFO', '执行开始: ' + execId);
          connectWs(execId);
        } else {
          showToast(r.message || '执行失败', 'error');
          setExecuting(false);
        }
      })
      .catch(() => {
        setExecuting(false);
        showToast('执行失败', 'error');
      });
  }

  function addLog(level: string, message: string, type = 'log', status = '') {
    setLogLines((ls) =>
      ls.concat([
        {
          level,
          message,
          type,
          status,
          timestamp: new Date().toISOString(),
        },
      ]),
    );
  }

  /* ── MiniMap 节点颜色 ── */
  const miniMapNodeColor = useCallback((n: Node) => {
    const cls = n.className || '';
    if (cls.includes('node-source')) return '#4CAF50';
    if (cls.includes('node-processor')) return '#2196F3';
    if (cls.includes('node-sink')) return '#F44336';
    return '#999';
  }, []);

  /* ── 配置面板节点更新 ── */
  function handleConfigChange(updated: RFNode) {
    setNodes((nds) => nds.map((n) => (n.id === updated.id ? updated : n)));
    setConfigNode(null);
  }

  /* ── 拖拽节点边界约束 ── */
  function onNodeDragStop(_e: React.MouseEvent, node: Node) {
    const bounds = reactFlowWrapper.current?.getBoundingClientRect();
    if (!bounds) return;
    const maxX = Math.max(0, bounds.width - 180);
    const maxY = Math.max(0, bounds.height - 100);
    const cx = Math.max(0, Math.min(node.position.x, maxX));
    const cy = Math.max(0, Math.min(node.position.y, maxY));
    if (cx !== node.position.x || cy !== node.position.y) {
      setNodes((nds) =>
        nds.map((n) =>
          n.id === node.id
            ? { ...n, position: { x: cx, y: cy } }
            : n,
        ),
      );
    }
  }

  /* ── render ── */
  return (
    <div>
      <Toolbar
        pipelineId={pipelineId}
        onNew={handleNew}
        onSave={handleSave}
        onExecute={handleExecute}
        onValidate={handleValidate}
        executing={executing}
      />

      <div className="main-layout">
        <ToolboxPanel />

        <div className="canvas-area" ref={reactFlowWrapper}>
          <ReactFlow
            nodes={nodes}
            edges={edges}
            onNodesChange={onNodesChange as (changes: NodeChange[]) => void}
            onEdgesChange={onEdgesChange as (changes: EdgeChange[]) => void}
            onConnect={onConnect}
            onNodeDoubleClick={onNodeDoubleClick}
            onNodeDragStop={onNodeDragStop}
            onDrop={onDrop as unknown as (e: React.DragEvent) => void}
            onDragOver={onDragOver as unknown as (e: React.DragEvent) => void}
            nodeTypes={nodeTypes}
            fitView
          >
            <Controls />
            <Background gap={16} color="#ddd" />
            <MiniMap nodeColor={miniMapNodeColor} />
          </ReactFlow>
        </div>
      </div>

      {picker && (
        <PluginPicker
          role={picker.role}
          onSelect={handlePluginSelect}
          onClose={() => setPicker(null)}
        />
      )}

      {configNode && (
        <ConfigPanel
          node={configNode}
          plugins={plugins}
          onChange={handleConfigChange}
          onClose={() => setConfigNode(null)}
        />
      )}

      <LogPanel
        visible={showLog}
        lines={logLines}
        onClear={() => setLogLines([])}
        onClose={() => setShowLog(false)}
      />

      <Toast
        toast={toast}
        type={toastType.current}
        onDone={() => setToast(null)}
      />
    </div>
  );
}
