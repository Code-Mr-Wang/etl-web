package com.etl.webapp.config;

import com.etl.webapp.websocket.ExecutionWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置 — 注册执行日志/节点状态推送端点。
 *
 * <p>端点格式：/ws/execution/{executionId}</p>
 * <p>前端建立连接后，服务端实时推送：</p>
 * <ul>
 *   <li>日志消息：{type:"log", level:"INFO", message:"...", timestamp:"..."}</li>
 *   <li>节点状态：{type:"nodeStatus", nodeId:"...", nodeName:"...", status:"RUNNING", timestamp:"..."}</li>
 * </ul>
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private ExecutionWebSocketHandler executionHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(executionHandler, "/ws/execution/{executionId}")
                .setAllowedOrigins("*");
    }
}
