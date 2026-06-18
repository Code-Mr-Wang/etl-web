package com.etl.webapp.controller;

import com.etl.webapp.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 简单登录认证 API — 适用于开发环境。
 *
 * <p>使用 Bearer Token 机制：登录后返回 token，后续请求通过
 * {@code Authorization: Bearer <token>} 头携带。</p>
 */
@Tag(name = "00-登录认证", description = "用户登录、退出和会话检查")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** 硬编码账号（生产环境应替换为数据库） */
    private static final Map<String, String> USERS = new ConcurrentHashMap<>();
    static {
        USERS.put("admin", "admin123");
        USERS.put("developer", "dev123");
    }

    /** token → 用户名 映射 */
    static final Map<String, String> TOKEN_USER_MAP = new ConcurrentHashMap<>();

    @Operation(summary = "用户登录", description = "验证用户名密码，返回 Bearer Token")
    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "");

        String expectedPwd = USERS.get(username);
        if (expectedPwd == null || !expectedPwd.equals(password)) {
            return ApiResponse.error(401, "用户名或密码错误");
        }

        // 生成新 token（旧 token 自动失效）
        String token = UUID.randomUUID().toString();
        TOKEN_USER_MAP.put(token, username);

        return ApiResponse.ok(Map.of(
                "username", username,
                "token", token,
                "message", "登录成功"
        ));
    }

    @Operation(summary = "退出登录", description = "销毁当前 token")
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            TOKEN_USER_MAP.remove(token);
        }
        return ApiResponse.ok();
    }

    @Operation(summary = "检查登录状态", description = "校验 token 有效性，返回当前用户")
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String username = resolveUser(authHeader);
        if (username == null) {
            return ApiResponse.error(401, "未登录或 token 已失效");
        }
        return ApiResponse.ok(Map.of(
                "username", username,
                "authenticated", true
        ));
    }

    /** 工具：从 Authorization 头解析用户名 */
    public static String resolveUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        String token = authHeader.substring(7);
        return TOKEN_USER_MAP.get(token);
    }
}
