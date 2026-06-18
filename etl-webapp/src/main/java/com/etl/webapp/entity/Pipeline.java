package com.etl.webapp.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 流程表 — 存储所有 ETL 流程的定义。
 *
 * <p>节点和连线以 JSON 数组形式存储，与前端 React Flow 数据模型完全对齐。</p>
 */
@Entity
@Table(name = "etl_pipeline")
public class Pipeline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** 流程 UUID（前端生成的业务 ID） */
    @Column(name = "pipeline_id", unique = true, nullable = false, length = 64)
    private String pipelineId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", length = 2000)
    private String description;

    /** 标签列表（JSON 数组字符串，如 ["test","daily"]） */
    @Column(name = "tags", columnDefinition = "CLOB")
    private String tags;

    /** 节点列表（JSON 数组，存储 PipelineNode 列表） */
    @Column(name = "nodes", columnDefinition = "CLOB", nullable = false)
    private String nodes;

    /** 连线列表（JSON 数组，存储 PipelineEdge 列表） */
    @Column(name = "edges", columnDefinition = "CLOB", nullable = false)
    private String edges;

    /** 布局数据（JSON，存 React Flow viewport 等） */
    @Column(name = "layout", columnDefinition = "CLOB")
    private String layout;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPipelineId() { return pipelineId; }
    public void setPipelineId(String pipelineId) { this.pipelineId = pipelineId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getNodes() { return nodes; }
    public void setNodes(String nodes) { this.nodes = nodes; }
    public String getEdges() { return edges; }
    public void setEdges(String edges) { this.edges = edges; }
    public String getLayout() { return layout; }
    public void setLayout(String layout) { this.layout = layout; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
