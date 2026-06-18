package com.etl.webapp.service;

import com.etl.core.model.PipelineConfig;
import com.etl.core.model.PipelineEdge;
import com.etl.core.model.PipelineNode;
import com.etl.core.registry.PluginRegistry;
import com.etl.webapp.entity.Pipeline;
import com.etl.webapp.repository.PipelineRepository;
import com.etl.webapp.common.GlobalExceptionHandler.NotFoundException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Type;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 流程服务 — CRUD + 校验。
 */
@Service
public class PipelineService {

    private static final Logger log = LoggerFactory.getLogger(PipelineService.class);
    private static final Gson gson = new GsonBuilder().create();
    private static final Type NODE_LIST_TYPE = new TypeToken<List<PipelineNode>>(){}.getType();
    private static final Type EDGE_LIST_TYPE = new TypeToken<List<PipelineEdge>>(){}.getType();
    private static final Type STRING_LIST_TYPE = new TypeToken<List<String>>(){}.getType();

    @Autowired
    private PipelineRepository pipelineRepository;

    @Autowired
    private PluginRegistry pluginRegistry;

    /** 分页获取流程列表 */
    public Page<Pipeline> listPipelines(Pageable pageable, String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            return pipelineRepository.findByNameContainingIgnoreCase(keyword, pageable);
        }
        return pipelineRepository.findAll(pageable);
    }

    /** 获取单个流程详情（转换为 PipelineConfig） */
    public PipelineConfig getPipeline(String pipelineId) {
        Pipeline entity = pipelineRepository.findByPipelineId(pipelineId)
                .orElseThrow(() -> new NotFoundException("流程不存在: " + pipelineId));
        return toConfig(entity);
    }

    /** 创建新流程 */
    @Transactional
    public PipelineConfig createPipeline(PipelineConfig config) {
        if (config.getPipelineId() == null || config.getPipelineId().isBlank()) {
            config.setPipelineId(UUID.randomUUID().toString());
        }
        if (pipelineRepository.existsByPipelineId(config.getPipelineId())) {
            throw new IllegalArgumentException("流程 ID 已存在: " + config.getPipelineId());
        }

        Pipeline entity = toEntity(config);
        entity = pipelineRepository.save(entity);
        log.info("流程已创建: {} ({})", config.getName(), config.getPipelineId());
        return toConfig(entity);
    }

    /** 更新流程 */
    @Transactional
    public PipelineConfig updatePipeline(String pipelineId, PipelineConfig config) {
        Pipeline entity = pipelineRepository.findByPipelineId(pipelineId)
                .orElseThrow(() -> new NotFoundException("流程不存在: " + pipelineId));

        if (config.getName() != null) entity.setName(config.getName());
        if (config.getDescription() != null) entity.setDescription(config.getDescription());
        if (config.getTags() != null) entity.setTags(gson.toJson(config.getTags()));
        if (config.getNodes() != null) entity.setNodes(gson.toJson(config.getNodes()));
        if (config.getEdges() != null) entity.setEdges(gson.toJson(config.getEdges()));
        if (config.getLayout() != null) entity.setLayout(config.getLayout());

        entity = pipelineRepository.save(entity);
        log.info("流程已更新: {} ({})", entity.getName(), pipelineId);
        return toConfig(entity);
    }

    /** 删除流程 */
    @Transactional
    public void deletePipeline(String pipelineId) {
        Pipeline entity = pipelineRepository.findByPipelineId(pipelineId)
                .orElseThrow(() -> new NotFoundException("流程不存在: " + pipelineId));
        pipelineRepository.delete(entity);
        log.info("流程已删除: {}", pipelineId);
    }

    /** 校验流程合法性 */
    public Map<String, Object> validatePipeline(String pipelineId) {
        PipelineConfig config = getPipeline(pipelineId);
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // 1. 检查未定稿节点
        if (config.hasDraftNode()) {
            List<String> draftIds = config.getNodes().stream()
                    .filter(PipelineNode::isDraft)
                    .map(PipelineNode::getId)
                    .collect(Collectors.toList());
            errors.add("存在未定稿节点: " + draftIds);
        }

        // 2. 端口匹配检查
        for (PipelineNode node : config.getNodes()) {
            if (node.isDraft()) continue;
            var manifest = pluginRegistry.getById(node.getPluginId());
            if (manifest == null) {
                errors.add("节点 " + node.getDisplayName() + " 关联的插件 " + node.getPluginId() + " 不存在");
                continue;
            }

            int inCount = config.incomingEdgesOf(node.getId()).size();
            int outCount = 0;
            for (PipelineEdge e : config.getEdges()) {
                if (e.getSource().equals(node.getId())) outCount++;
            }

            if (manifest.getPorts() != null) {
                int minIn = manifest.getPorts().getMinInputs();
                int maxIn = manifest.getPorts().getMaxInputs();
                int minOut = manifest.getPorts().getMinOutputs();
                int maxOut = manifest.getPorts().getMaxOutputs();

                if (inCount < minIn) errors.add("节点 " + node.getDisplayName() + " 入边不足：需要 ≥" + minIn + "，实际 " + inCount);
                if (maxIn >= 0 && inCount > maxIn) errors.add("节点 " + node.getDisplayName() + " 入边超限：需要 ≤" + maxIn + "，实际 " + inCount);
                if (outCount < minOut) errors.add("节点 " + node.getDisplayName() + " 出边不足：需要 ≥" + minOut + "，实际 " + outCount);
                if (maxOut >= 0 && outCount > maxOut) errors.add("节点 " + node.getDisplayName() + " 出边超限：需要 ≤" + maxOut + "，实际 " + outCount);
            }
        }

        // 3. 必填配置项检查
        for (PipelineNode node : config.getNodes()) {
            if (node.isDraft()) continue;
            var manifest = pluginRegistry.getById(node.getPluginId());
            if (manifest == null || manifest.getConfigSchema() == null || manifest.getConfigSchema().getFields() == null) continue;

            Map<String, Object> nodeConfig = node.getConfig() != null ? node.getConfig() : Collections.emptyMap();
            for (var field : manifest.getConfigSchema().getFields()) {
                if (field.isRequired() && !nodeConfig.containsKey(field.getName())) {
                    warnings.add("节点 " + node.getDisplayName() + " 缺少必填字段: " + field.getLabel());
                }
            }
        }

        boolean valid = errors.isEmpty();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("valid", valid);
        result.put("errors", errors);
        result.put("warnings", warnings);
        return result;
    }

    // ── 内部转换 ──

    private PipelineConfig toConfig(Pipeline entity) {
        PipelineConfig config = new PipelineConfig();
        config.setPipelineId(entity.getPipelineId());
        config.setName(entity.getName());
        config.setDescription(entity.getDescription());
        config.setLayout(entity.getLayout());
        config.setCreatedAt(entity.getCreatedAt() != null
                ? entity.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() : 0L);
        config.setUpdatedAt(entity.getUpdatedAt() != null
                ? entity.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() : 0L);

        try {
            if (entity.getTags() != null) config.setTags(gson.fromJson(entity.getTags(), STRING_LIST_TYPE));
            if (entity.getNodes() != null) config.setNodes(gson.fromJson(entity.getNodes(), NODE_LIST_TYPE));
            if (entity.getEdges() != null) config.setEdges(gson.fromJson(entity.getEdges(), EDGE_LIST_TYPE));
        } catch (Exception e) {
            log.warn("JSON 反序列化部分字段失败: {}", e.getMessage());
        }

        return config;
    }

    private Pipeline toEntity(PipelineConfig config) {
        Pipeline entity = new Pipeline();
        entity.setPipelineId(config.getPipelineId());
        entity.setName(config.getName() != null ? config.getName() : "未命名流程");
        entity.setDescription(config.getDescription());
        entity.setTags(config.getTags() != null ? gson.toJson(config.getTags()) : null);
        entity.setNodes(config.getNodes() != null ? gson.toJson(config.getNodes()) : "[]");
        entity.setEdges(config.getEdges() != null ? gson.toJson(config.getEdges()) : "[]");
        entity.setLayout(config.getLayout());
        return entity;
    }
}
