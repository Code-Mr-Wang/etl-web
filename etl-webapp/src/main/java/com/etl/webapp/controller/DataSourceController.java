package com.etl.webapp.controller;

import com.etl.webapp.common.ApiResponse;
import com.etl.webapp.entity.DataSourceEntity;
import com.etl.webapp.service.DataSourceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 数据源管理 REST API
 */
@RestController
@RequestMapping("/api/datasources")
public class DataSourceController {

    private final DataSourceService dataSourceService;

    public DataSourceController(DataSourceService dataSourceService) {
        this.dataSourceService = dataSourceService;
    }

    /** 分页查询数据源 */
    @GetMapping
    public ApiResponse<Page<DataSourceEntity>> list(
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(dataSourceService.list(keyword, pageable));
    }

    /** 获取单个数据源 */
    @GetMapping("/{id}")
    public ApiResponse<DataSourceEntity> getById(@PathVariable Long id) {
        return dataSourceService.getById(id)
                .map(ApiResponse::ok)
                .orElse(ApiResponse.error(404, "数据源不存在"));
    }

    /** 按插件类型查询 */
    @GetMapping("/plugin/{pluginId}")
    public ApiResponse<List<DataSourceEntity>> findByPluginId(@PathVariable String pluginId) {
        return ApiResponse.ok(dataSourceService.findByPluginId(pluginId));
    }

    /** 创建数据源 */
    @PostMapping
    public ApiResponse<DataSourceEntity> create(@RequestBody DataSourceEntity entity) {
        DataSourceEntity saved = dataSourceService.create(entity);
        return ApiResponse.ok(saved);
    }

    /** 更新数据源 */
    @PutMapping("/{id}")
    public ApiResponse<DataSourceEntity> update(@PathVariable Long id, @RequestBody DataSourceEntity entity) {
        DataSourceEntity updated = dataSourceService.update(id, entity);
        return ApiResponse.ok(updated);
    }

    /** 删除数据源 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dataSourceService.delete(id);
        return ApiResponse.ok(null);
    }

    /** 测试连接（用解密后的密码尝试连接） */
    @PostMapping("/{id}/test")
    public ApiResponse<Map<String, Object>> testConnection(@PathVariable Long id) {
        boolean success = false;
        String message = "暂未实现连接测试，请在流程执行时验证。";
        // TODO: 根据 pluginId 和数据源配置执行实际的连接测试
        return ApiResponse.ok(Map.of("success", success, "message", message));
    }
}
