/**
 * ETL 流程相关的领域类型定义。
 * 从原 static/app.js 的隐式数据结构抽出,供组件与 API 共享。
 */

/** 插件在拓扑中的角色 */
export type NodeRole = 'SOURCE' | 'PROCESSOR' | 'SINK';

/** 节点执行状态(与后端 ExecutionNodeStatus 对齐) */
export type ExecStatus =
  | 'PENDING'
  | 'RUNNING'
  | 'COMPLETED'
  | 'FAILED'
  | 'SKIPPED';

/** 配置字段类型(与后端 ConfigFieldType 对齐) */
export type ConfigFieldType =
  | 'STRING'
  | 'INTEGER'
  | 'NUMBER'
  | 'BOOLEAN'
  | 'ENUM'
  | 'TEXT_AREA'
  | 'PASSWORD';

/** 枚举选项 */
export interface ConfigOption {
  value: string;
  label: string;
}

/** 插件配置字段描述 */
export interface ConfigField {
  name: string;
  label: string;
  type: ConfigFieldType;
  required?: boolean;
  defaultValue?: unknown;
  placeholder?: string;
  group?: string;
  options?: ConfigOption[];
  /** 自定义键的合集,放行宽松校验 */
  [k: string]: unknown;
}

/** 字段分组 */
export interface ConfigGroup {
  name: string;
  label: string;
}

/** 插件配置 Schema */
export interface ConfigSchema {
  fields?: ConfigField[];
  groups?: ConfigGroup[];
}

/** 插件元信息(后端 PluginInfoVO) */
export interface Plugin {
  id: string;
  displayName?: string;
  description?: string;
  role?: NodeRole;
  configSchema?: ConfigSchema;
}

/** 节点上携带的业务数据(ReactFlow node.data) */
export interface NodeData {
  role?: NodeRole;
  pluginId?: string;
  label?: string;
  icon?: string;
  description?: string;
  config?: Record<string, unknown>;
  execStatus?: ExecStatus;
  /** 是否绘制 source handle */
  source?: boolean;
  /** 是否绘制 target handle */
  target?: boolean;
}

/** ReactFlow 节点(精简,够本项目用) */
export interface RFNode {
  id: string;
  type?: string;
  position: { x: number; y: number };
  data: NodeData;
  className?: string;
}

/** ReactFlow 边 */
export interface RFEdge {
  id: string;
  source: string;
  target: string;
  label?: string;
  animated?: boolean;
  style?: Record<string, string>;
}

/** 保存流程时的节点 DTO */
export interface PipelineNodeDTO {
  id: string;
  pluginId: string | null;
  displayName: string;
  role: NodeRole | '';
  draft: boolean;
  config: Record<string, unknown>;
  x: number;
  y: number;
}

/** 保存流程时的边 DTO */
export interface PipelineEdgeDTO {
  id: string;
  source: string;
  target: string;
  label: string;
}

/** 保存/更新流程的请求体 */
export interface PipelineSaveBody {
  pipelineId?: string;
  name: string;
  description: string;
  nodes: PipelineNodeDTO[];
  edges: PipelineEdgeDTO[];
}

/** 统一响应包装(后端 ApiResponse) */
export interface ApiResponse<T> {
  code: number;
  message?: string;
  data: T;
}

/** 保存/更新流程返回 */
export interface PipelineSaveResult {
  pipelineId: string;
  name?: string;
}

/** 校验结果 */
export interface ValidationResult {
  valid: boolean;
  errors?: string[];
}

/** 执行返回 */
export interface ExecutionResult {
  executionId: string;
}

/** WebSocket 消息(后端 ExecutionWebSocketHandler 推送) */
export interface ExecutionMessage {
  level?: string;
  message?: string;
  type?: string;
  status?: string;
  nodeId?: string;
}

/** 日志面板一行 */
export interface LogLine {
  level: string;
  message: string;
  type: string;
  status: string;
  timestamp: string;
}
