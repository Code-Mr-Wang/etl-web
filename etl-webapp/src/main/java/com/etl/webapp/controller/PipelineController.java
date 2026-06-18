package com.etl.webapp.controller;

import com.etl.core.model.PipelineConfig;
import com.etl.webapp.common.ApiResponse;
import com.etl.webapp.service.ExecutionEngine;
import com.etl.webapp.service.PipelineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 流程 API — 标准 CRUD + 校验 + 执行触发。
 */
@Tag(name = "02-流程管理", description = "ETL 流程（Pipeline）的创建、查询、更新、删除、校验与执行")
@RestController
@RequestMapping("/api/pipelines")
public class PipelineController {

    @Autowired
    private PipelineService pipelineService;

    @Autowired
    private ExecutionEngine executionEngine;

    /** GET /api/pipelines — 分页获取流程列表 */
    @Operation(summary = "获取流程列表", description = "分页查询所有 ETL 流程，支持按关键词搜索名称")
    @GetMapping
    public ApiResponse<Page<PipelineConfig>> listPipelines(
            @Parameter(description = "分页参数（page, size, sort）")
            @PageableDefault(size = 20) Pageable pageable,
            @Parameter(description = "按名称关键词搜索（可选）")
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(
                pipelineService.listPipelines(pageable, keyword)
                        .map(this::toBriefConfig));
    }

    /** GET /api/pipelines/{id} — 获取单个流程详情 */
    @Operation(summary = "获取流程详情", description = "根据 pipelineId 获取单个流程的完整定义（含节点和连线）")
    @GetMapping("/{pipelineId}")
    public ApiResponse<PipelineConfig> getPipeline(
            @Parameter(description = "流程 ID（UUID）")
            @PathVariable String pipelineId) {
        return ApiResponse.ok(pipelineService.getPipeline(pipelineId));
    }

    /** POST /api/pipelines — 创建新流程 */
    @Operation(summary = "创建流程", description = "创建新的 ETL 流程，自动生成 pipelineId（未提供时）")
    @PostMapping
    public ApiResponse<PipelineConfig> createPipeline(
            @Parameter(description = "流程定义 JSON")
            @Valid @RequestBody PipelineConfig config) {
        return ApiResponse.ok(pipelineService.createPipeline(config));
    }

    /** PUT /api/pipelines/{id} — 更新流程 */
    @Operation(summary = "更新流程", description = "更新已有流程的定义（名称、描述、节点、连线等）")
    @PutMapping("/{pipelineId}")
    public ApiResponse<PipelineConfig> updatePipeline(
            @Parameter(description = "流程 ID（UUID）")
            @PathVariable String pipelineId,
            @Parameter(description = "更新后的流程定义 JSON")
            @Valid @RequestBody PipelineConfig config) {
        return ApiResponse.ok(pipelineService.updatePipeline(pipelineId, config));
    }

    /** DELETE /api/pipelines/{id} — 删除流程 */
    @Operation(summary = "删除流程", description = "根据 pipelineId 删除流程及其关联数据")
    @DeleteMapping("/{pipelineId}")
    public ApiResponse<Void> deletePipeline(
            @Parameter(description = "流程 ID（UUID）")
            @PathVariable String pipelineId) {
        pipelineService.deletePipeline(pipelineId);
        return ApiResponse.ok();
    }

    /** POST /api/pipelines/{id}/validate — 校验流程合法性 */
    @Operation(summary = "校验流程", description = "检查流程的节点连接、端口匹配、必填配置等合法性")
    @PostMapping("/{pipelineId}/validate")
    public ApiResponse<Map<String, Object>> validatePipeline(
            @Parameter(description = "流程 ID（UUID）")
            @PathVariable String pipelineId) {
        return ApiResponse.ok(pipelineService.validatePipeline(pipelineId));
    }

    /** POST /api/pipelines/{id}/execute — 触发执行 */
    @Operation(summary = "触发执行", description = "异步执行指定流程，返回 executionId 用于查询状态和日志")
    @PostMapping("/{pipelineId}/execute")
    public ApiResponse<Map<String, String>> executePipeline(
            @Parameter(description = "流程 ID（UUID）")
            @PathVariable String pipelineId,
            @Parameter(description = "触发用户（默认 system）")
            @RequestParam(defaultValue = "system") String triggerUser) {
        String executionId = executionEngine.execute(pipelineId, triggerUser);
        return ApiResponse.ok(Map.of(
                "executionId", executionId,
                "pipelineId", pipelineId,
                "status", "RUNNING"
        ));
    }

    /** 列表视图：仅返回简要信息（不含 nodes/edges 详细数据，减少传输量） */
    private PipelineConfig toBriefConfig(com.etl.webapp.entity.Pipeline entity) {
        PipelineConfig brief = new PipelineConfig();
        brief.setPipelineId(entity.getPipelineId());
        brief.setName(entity.getName());
        brief.setDescription(entity.getDescription());
        if (entity.getCreatedAt() != null)
            brief.setCreatedAt(entity.getCreatedAt()
                    .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        if (entity.getUpdatedAt() != null)
            brief.setUpdatedAt(entity.getUpdatedAt()
                    .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        return brief;
    }
}
