package com.etl.webapp.controller;

import com.etl.core.meta.PluginManifest;
import com.etl.core.registry.PluginRegistry;
import com.etl.spi.enums.Role;
import com.etl.webapp.common.ApiResponse;
import com.etl.webapp.common.GlobalExceptionHandler.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 插件 API — 提供插件查询和 Manifest 获取。
 */
@Tag(name = "03-插件管理", description = "查询已注册的 ETL 插件列表、按角色筛选、查看插件 Manifest")
@RestController
@RequestMapping("/api/plugins")
public class PluginController {

    @Autowired
    private PluginRegistry pluginRegistry;

    /** GET /api/plugins — 获取所有插件列表 */
    @Operation(summary = "获取所有插件", description = "返回全部已注册的 ETL 插件列表（含 SOURCE / PROCESSOR / SINK）")
    @GetMapping
    public ApiResponse<List<PluginManifest>> listPlugins() {
        return ApiResponse.ok(pluginRegistry.getAllManifests());
    }

    /** GET /api/plugins/{role} — 按角色筛选插件（如 SOURCE / PROCESSOR / SINK） */
    @Operation(summary = "按角色筛选插件", description = "根据角色类型（SOURCE / PROCESSOR / SINK）筛选插件")
    @GetMapping("/{role}")
    public ApiResponse<List<PluginManifest>> listByRole(
            @Parameter(description = "角色类型：SOURCE（数据源）、PROCESSOR（处理器）、SINK（输出源）")
            @PathVariable String role) {
        try {
            Role roleEnum = Role.valueOf(role.toUpperCase());
            return ApiResponse.ok(pluginRegistry.getManifestsByRole(roleEnum));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("无效的角色: " + role + "，可选值: SOURCE, PROCESSOR, SINK");
        }
    }

    /** GET /api/plugins/{id}/manifest — 获取单个插件的完整 Manifest */
    @Operation(summary = "获取插件 Manifest", description = "根据插件 ID 获取单个插件的完整元数据描述（含配置 schema）")
    @GetMapping("/{id}/manifest")
    public ApiResponse<PluginManifest> getManifest(
            @Parameter(description = "插件 ID（如 groovy-processor, excel-sink）")
            @PathVariable String id) {
        PluginManifest manifest = pluginRegistry.getById(id);
        if (manifest == null) {
            throw new NotFoundException("插件不存在: " + id);
        }
        return ApiResponse.ok(manifest);
    }
}
