import { useEffect, useRef } from 'react';
import { getToken } from '../auth/authStorage';
import type { ExecutionMessage } from '../types/pipeline';

/**
 * 执行日志 WebSocket 订阅。
 *
 * 后端在 /ws/execution/{executionId} 推送日志/节点状态消息,
 * 由于浏览器 WebSocket API 不支持自定义 Header,token 走查询参数
 * ?token=...(后端 AuthFilter.extractToken 已支持)。
 *
 * 用法:const { connect } = useExecutionSocket({ onMessage, onClose, onError });
 *      connect(executionId);
 */
interface UseExecutionSocketOpts {
  onMessage: (msg: ExecutionMessage) => void;
  onClose?: (ev: CloseEvent) => void;
  onError?: (ev: Event) => void;
}

export function useExecutionSocket(opts: UseExecutionSocketOpts) {
  const wsRef = useRef<WebSocket | null>(null);
  // 用 ref 持有最新回调,避免回调变化导致重连
  const optsRef = useRef(opts);
  optsRef.current = opts;

  function connect(executionId: string) {
    // 先关掉可能存在的旧连接
    if (wsRef.current) {
      try {
        wsRef.current.onclose = null;
        wsRef.current.close();
      } catch {
        /* ignore */
      }
      wsRef.current = null;
    }

    const proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
    const token = getToken() || '';
    const url =
      proto +
      '//' +
      location.host +
      '/ws/execution/' +
      encodeURIComponent(executionId) +
      '?token=' +
      encodeURIComponent(token);

    const ws = new WebSocket(url);
    wsRef.current = ws;

    ws.onmessage = (evt) => {
      try {
        const msg = JSON.parse(evt.data) as ExecutionMessage;
        optsRef.current.onMessage(msg);
      } catch {
        /* 忽略非 JSON 消息 */
      }
    };
    ws.onclose = (ev) => optsRef.current.onClose?.(ev);
    ws.onerror = (ev) => optsRef.current.onError?.(ev);
  }

  function disconnect() {
    if (wsRef.current) {
      try {
        wsRef.current.close();
      } catch {
        /* ignore */
      }
      wsRef.current = null;
    }
  }

  // 组件卸载时断开
  useEffect(() => {
    return () => {
      if (wsRef.current) {
        try {
          wsRef.current.onclose = null;
          wsRef.current.close();
        } catch {
          /* ignore */
        }
        wsRef.current = null;
      }
    };
  }, []);

  return { connect, disconnect };
}
