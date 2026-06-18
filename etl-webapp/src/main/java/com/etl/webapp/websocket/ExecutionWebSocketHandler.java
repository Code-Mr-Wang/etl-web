package com.etl.webapp.websocket;

import com.etl.core.executor.DAGNode;
import com.etl.core.executor.ExecutionListener;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 执行 WebSocket 处理器 — 管理每个执行 ID 对应的 WebSocket 会话，
 * 提供 sendLog / sendNodeStatus 方法供 ExecutionEngine 调用。
 *
 * <p>同时实现 ExecutionListener，接收 DAGExecutor 的事件回调并自动推送给前端。</p>
 */
@Component
public class ExecutionWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ExecutionWebSocketHandler.class);
    private static final Gson gson = new GsonBuilder().create();

    /** executionId → WebSocket 会话集合（支持多客户端同时监听） */
    private final Map<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String executionId = extractExecutionId(session);
        if (executionId != null) {
            sessions.computeIfAbsent(executionId, k -> ConcurrentHashMap.newKeySet()).add(session);
            log.info("WebSocket 连接建立: executionId={}, sessionId={}", executionId, session.getId());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String executionId = extractExecutionId(session);
        if (executionId != null) {
            Set<WebSocketSession> set = sessions.get(executionId);
            if (set != null) {
                set.remove(session);
                if (set.isEmpty()) sessions.remove(executionId);
            }
            log.info("WebSocket 连接关闭: executionId={}, sessionId={}", executionId, session.getId());
        }
    }

    /** 推送日志消息 */
    public void sendLog(String executionId, String level, String message) {
        Map<String, Object> msg = Map.of(
                "type", "log",
                "level", level,
                "message", message,
                "timestamp", Instant.now().toString()
        );
        broadcast(executionId, msg);
    }

    /** 推送节点状态 */
    public void sendNodeStatus(String executionId, String nodeId, String nodeName, String status) {
        Map<String, Object> msg = Map.of(
                "type", "nodeStatus",
                "nodeId", nodeId,
                "nodeName", nodeName,
                "status", status,
                "timestamp", Instant.now().toString()
        );
        broadcast(executionId, msg);
    }

    /** 创建一个 ExecutionListener，自动转发事件到对应 executionId 的 WebSocket 会话 */
    public ExecutionListener createListener(String executionId) {
        return new ExecutionListener() {
            @Override
            public void onNodeStatus(String nodeId, String nodeName, DAGNode.NodeStatus status) {
                sendNodeStatus(executionId, nodeId, nodeName, status.name());
            }

            @Override
            public void onLog(String level, String message) {
                sendLog(executionId, level, message);
            }

            @Override
            public void onPipelineStart(int nodeCount, int levelCount) {
                sendLog(executionId, "INFO",
                        String.format("流程开始执行: %d 个节点, %d 层", nodeCount, levelCount));
            }

            @Override
            public void onPipelineFinish(com.etl.core.executor.DAGExecutionResult result) {
                sendLog(executionId, "INFO",
                        String.format("流程执行完成, 耗时 %d ms, 总行数 %d",
                                result.getElapsedMs(), result.getTotalRows()));
            }
        };
    }

    /** 向指定 executionId 的所有会话广播 */
    private void broadcast(String executionId, Object message) {
        Set<WebSocketSession> set = sessions.get(executionId);
        if (set == null || set.isEmpty()) return;

        String json = gson.toJson(message);
        TextMessage text = new TextMessage(json);
        for (WebSocketSession session : set) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(text);
                } catch (IOException e) {
                    log.warn("WebSocket 发送失败: {}", e.getMessage());
                }
            }
        }
    }

    /** 从 URI 路径提取 executionId */
    private String extractExecutionId(WebSocketSession session) {
        String path = session.getUri() != null ? session.getUri().getPath() : "";
        // /ws/execution/{executionId}
        String prefix = "/ws/execution/";
        int idx = path.indexOf(prefix);
        if (idx >= 0) {
            String id = path.substring(idx + prefix.length());
            // 去掉可能的查询参数
            int qIdx = id.indexOf('?');
            if (qIdx >= 0) id = id.substring(0, qIdx);
            return id.isEmpty() ? null : id;
        }
        return null;
    }
}
