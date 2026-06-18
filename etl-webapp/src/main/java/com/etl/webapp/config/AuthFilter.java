package com.etl.webapp.config;

import com.etl.webapp.controller.AuthController;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

/**
 * 认证过滤器 — 拦截 /api/ 请求，校验 Bearer Token。
 *
 * <p>放行的路径：</p>
 * <ul>
 *   <li>POST /api/auth/login — 登录接口</li>
 *   <li>GET /api — API 根路径（系统信息）</li>
 *   <li>GET /api/ — 同上（带尾斜杠）</li>
 *   <li>/h2-console/** — H2 控制台</li>
 *   <li>/swagger-ui/** — Swagger UI</li>
 *   <li>/v3/api-docs/** — OpenAPI 规范</li>
 *   <li>静态资源路径</li>
 * </ul>
 */
@Component
@Order(1)
public class AuthFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(AuthFilter.class);

    /** 不需要认证的路径前缀 */
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login",
            "/h2-console",
            "/swagger-ui",
            "/v3/api-docs"
    );

    /** 精确匹配的不需要认证的路径 */
    private static final Set<String> PUBLIC_EXACT = Set.of(
            "/api",
            "/api/"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getRequestURI();

        // 1. 非受保护路径直接放行（静态资源等）
        if (!path.startsWith("/api/") && !path.startsWith("/ws/")) {
            chain.doFilter(request, response);
            return;
        }

        // 2. 公开路径放行
        if (PUBLIC_EXACT.contains(path)) {
            chain.doFilter(request, response);
            return;
        }
        for (String prefix : PUBLIC_PATHS) {
            if (path.startsWith(prefix)) {
                chain.doFilter(request, response);
                return;
            }
        }

        // 3. 对于 OPTIONS 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        // 4. 验证 Bearer Token（支持 Header 和查询参数两种方式）
        String token = extractToken(req);
        String username = token != null ? AuthController.resolveUser("Bearer " + token) : null;

        if (username == null) {
            log.warn("认证失败: {} {} (无有效 token)", req.getMethod(), path);
            res.setContentType("application/json;charset=UTF-8");
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write("{\"code\":401,\"message\":\"未登录或 token 已失效，请先登录\"}");
            return;
        }

        // 认证通过
        chain.doFilter(request, response);
    }

    /** 提取 Token：优先从 Authorization Header 取，其次从查询参数 token 取（WebSocket 握手场景） */
    private String extractToken(HttpServletRequest req) {
        String authHeader = req.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        // WebSocket 握手时 JS 无法设置自定义 Header，通过查询参数传递
        String queryToken = req.getParameter("token");
        if (queryToken != null && !queryToken.isEmpty()) {
            return queryToken;
        }
        return null;
    }
}
