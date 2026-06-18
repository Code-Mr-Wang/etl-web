package com.etl.core.executor;

import com.etl.spi.enums.Role;
import java.util.ArrayList;
import java.util.List;

/**
 * DAG 节点模型 — 新架构：使用 Role 枚举（SOURCE/PROCESSOR/SINK），不再有 JOIN。
 */
public class DAGNode {
    private final String id;
    private final String name;
    private final Role role;
    private String pluginId;         // 插件标识符
    private int minInputs = 1;
    private int maxInputs = 1;
    private int minOutputs = 1;
    private int maxOutputs = 1;
    private NodeStatus status = NodeStatus.PENDING;
    private final List<DAGEdge> incomingEdges = new ArrayList<>();
    private final List<DAGEdge> outgoingEdges = new ArrayList<>();
    private Object config;           // 节点配置数据

    public enum NodeStatus { PENDING, RUNNING, COMPLETED, FAILED, SKIPPED }

    public DAGNode(String id, String name, Role role) {
        this.id = id;
        this.name = name;
        this.role = role;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Role getRole() { return role; }
    public String getPluginId() { return pluginId; }
    public void setPluginId(String pluginId) { this.pluginId = pluginId; }
    public int getMinInputs() { return minInputs; }
    public void setMinInputs(int minInputs) { this.minInputs = minInputs; }
    public int getMaxInputs() { return maxInputs; }
    public void setMaxInputs(int maxInputs) { this.maxInputs = maxInputs; }
    public int getMinOutputs() { return minOutputs; }
    public void setMinOutputs(int minOutputs) { this.minOutputs = minOutputs; }
    public int getMaxOutputs() { return maxOutputs; }
    public void setMaxOutputs(int maxOutputs) { this.maxOutputs = maxOutputs; }
    public NodeStatus getStatus() { return status; }
    public void setStatus(NodeStatus status) { this.status = status; }
    public List<DAGEdge> getIncomingEdges() { return incomingEdges; }
    public List<DAGEdge> getOutgoingEdges() { return outgoingEdges; }
    public Object getConfig() { return config; }
    public void setConfig(Object config) { this.config = config; }

    /** 是否为多输入节点（汇聚器特征）*/
    public boolean isMultiInput() { return minInputs >= 2 || maxInputs > 1 || maxInputs == -1; }

    /** 当前入边数 */
    public int getIncomingCount() { return incomingEdges.size(); }

    /** 当前出边数 */
    public int getOutgoingCount() { return outgoingEdges.size(); }
}
