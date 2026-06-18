package com.etl.core.executor;

/**
 * DAG 边模型 — 有向边，连接 source 和 target 两个节点。
 */
public class DAGEdge {
    private final String id;
    private final DAGNode source;
    private final DAGNode target;

    public DAGEdge(String id, DAGNode source, DAGNode target) {
        this.id = id;
        this.source = source;
        this.target = target;
    }

    public String getId() { return id; }
    public DAGNode getSource() { return source; }
    public DAGNode getTarget() { return target; }
}
