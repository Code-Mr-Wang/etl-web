package com.etl.webapp.controller;

import com.etl.webapp.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * API 根路径控制器 — 提供 /api 基础信息和可用端点列表。
 */
@Tag(name = "01-系统信息", description = "API 根路径，返回平台版本和可用端点列表")
@RestController
@RequestMapping({"/api", "/api/"})
public class ApiRootController {

    @Operation(summary = "获取 API 概览", description = "返回平台名称、版本号以及所有可用的 API 端点列表")
    @GetMapping
    public ApiResponse<Map<String, Object>> apiInfo() {
        return ApiResponse.ok(Map.of(
                "name", "ETL Web Platform",
                "version", "3.0.0",
                "endpoints", List.of(
                        "/api/auth/login",
                        "/api/plugins",
                        "/api/pipelines",
                        "/api/executions"
                )
        ));
    }
}
