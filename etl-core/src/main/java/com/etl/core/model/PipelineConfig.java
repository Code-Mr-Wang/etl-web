package com.etl.core.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 流程定义 — 完整的 ETL DAG 配置。
 *
 * <p>对应架构方案第三节的核心数据模型，nodes 和 edges 以 JSON 数组形式存储，
 * 与前端 React Flow 画布完全对齐，保存和加载无需额外转换。</p>
 */
public class PipelineConfig {

    /** 流程业务 ID（UUID） */
    private String pipelineId;

    /** 流程名称 */
    private String name;

    /** 流程描述 */
    private String description;

    /** 标签列表（JSON 数组字符串） */
    private List<String> tags;

    /** 节点列表 */
    private List<PipelineNode> nodes = new ArrayList<>();

    /** 连线列表 */
    private List<PipelineEdge> edges = new ArrayList<>();

    /** 布局数据（JSON 字符串，存 React Flow viewport 等） */
    private String layout;

    private long createdAt;
    private long updatedAt;

    public PipelineConfig() {}

    public PipelineConfig(String pipelineId, String name) {
        this.pipelineId = pipelineId;
        this.name = name;
    }

    /** 便捷方法：按 ID 查找节点 */
    public PipelineNode findNode(String nodeId) {
        if (nodes == null || nodeId == null) return null;
        return nodes.stream().filter(n -> nodeId.equals(n.getId())).findFirst().orElse(null);
    }

    /** 便捷方法：查找指向指定节点的所有上游边 */
    public List<PipelineEdge> incomingEdgesOf(String nodeId) {
        List<PipelineEdge> result = new ArrayList<>();
        if (edges == null) return result;
        for (PipelineEdge e : edges) {
            if (nodeId.equals(e.getTarget())) result.add(e);
        }
        return result;
    }

    /** 是否存在未定稿节点（影响执行可用性） */
    public boolean hasDraftNode() {
        if (nodes == null) return false;
        return nodes.stream().anyMatch(PipelineNode::isDraft);
    }

    public String getPipelineId() { return pipelineId; }
    public void setPipelineId(String pipelineId) { this.pipelineId = pipelineId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    public List<PipelineNode> getNodes() { return nodes; }
    public void setNodes(List<PipelineNode> nodes) { this.nodes = nodes; }
    public List<PipelineEdge> getEdges() { return edges; }
    public void setEdges(List<PipelineEdge> edges) { this.edges = edges; }
    public String getLayout() { return layout; }
    public void setLayout(String layout) { this.layout = layout; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
