package com.etl.webapp.controller;

import com.etl.webapp.common.ApiResponse;
import com.etl.webapp.entity.ExecutionRecord;
import com.etl.webapp.service.ExecutionEngine;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 执行 API — 查询状态/日志、取消。触发执行入口在 PipelineController。
 */
@Tag(name = "04-执行监控", description = "流程执行的状态查询、日志获取、取消操作")
@RestController
@RequestMapping("/api/executions")
public class ExecutionController {

    @Autowired
    private ExecutionEngine executionEngine;

    /** GET /api/executions/{id}/status — 获取执行状态 */
    @Operation(summary = "获取执行状态", description = "根据 executionId 查询当前执行进度和状态")
    @GetMapping("/{executionId}/status")
    public ApiResponse<ExecutionRecord> getStatus(
            @Parameter(description = "执行 ID（执行时返回的 UUID）")
            @PathVariable String executionId) {
        return ApiResponse.ok(executionEngine.getStatus(executionId));
    }

    /** GET /api/executions/{id}/log — 获取执行日志（断线重连补发） */
    @Operation(summary = "获取执行日志", description = "获取完整的执行日志记录，适用于断线重连后补发历史数据")
    @GetMapping("/{executionId}/log")
    public ApiResponse<ExecutionRecord> getLog(
            @Parameter(description = "执行 ID（UUID）")
            @PathVariable String executionId) {
        return ApiResponse.ok(executionEngine.getLog(executionId));
    }

    /** POST /api/executions/{id}/cancel — 取消执行 */
    @Operation(summary = "取消执行", description = "取消正在运行中的流程执行")
    @PostMapping("/{executionId}/cancel")
    public ApiResponse<Map<String, String>> cancel(
            @Parameter(description = "执行 ID（UUID）")
            @PathVariable String executionId) {
        executionEngine.cancel(executionId);
        return ApiResponse.ok(Map.of(
                "executionId", executionId,
                "status", "CANCELLED"
        ));
    }
}
