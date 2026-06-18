package com.etl.core.model;

/**
 * 流程连线定义 — 与前端 React Flow 的 Edge 数据模型对齐。
 */
public class PipelineEdge {

    /** 边 ID */
    private String id;

    /** 源节点 ID */
    private String source;

    /** 目标节点 ID */
    private String target;

    /** 可选标签（如汇聚器的关联键） */
    private String label;

    public PipelineEdge() {}

    public PipelineEdge(String id, String source, String target) {
        this.id = id;
        this.source = source;
        this.target = target;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
