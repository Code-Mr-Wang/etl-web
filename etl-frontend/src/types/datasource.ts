/** 数据源实体（对应后端 DataSourceEntity） */
export interface DataSourceEntity {
  id?: number;
  /** 数据源名称 */
  name: string;
  /** 关联的插件 ID（如 dm-plugin, jdbc-source） */
  pluginId: string;
  /** 主机地址 */
  host?: string;
  /** 端口 */
  port?: string;
  /** 数据库名/服务名 */
  databaseName?: string;
  /** 用户名 */
  username?: string;
  /** 密码（前端传明文，后端加密存储） */
  password?: string;
  /** 自定义图标标识 */
  icon?: string;
  /** 描述信息 */
  description?: string;
  /** 扩展配置 JSON */
  configJson?: string;
  createdAt?: string;
  updatedAt?: string;
}

/** 分页响应 */
export interface DataSourcePage {
  content: DataSourceEntity[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

/** 预定义图标选项 */
export const DATA_SOURCE_ICONS = [
  { key: 'database', label: '数据库', emoji: '🗄️' },
  { key: 'server', label: '服务器', emoji: '🖥️' },
  { key: 'cloud', label: '云', emoji: '☁️' },
  { key: 'file', label: '文件', emoji: '📁' },
  { key: 'api', label: 'API', emoji: '🔌' },
  { key: 'email', label: '邮件', emoji: '📧' },
  { key: 'mq', label: '消息队列', emoji: '📨' },
  { key: 'excel', label: 'Excel', emoji: '📊' },
  { key: 'custom', label: '自定义', emoji: '⚙️' },
] as const;

/** 根据 icon key 获取 emoji */
export function getIconEmoji(iconKey?: string): string {
  if (!iconKey) return '🗄️';
  const found = DATA_SOURCE_ICONS.find((i) => i.key === iconKey);
  return found?.emoji ?? '🗄️';
}
