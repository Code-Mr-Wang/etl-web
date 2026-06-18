package com.etl.core.executor;

import com.etl.core.meta.PluginManifest;
import com.etl.core.model.PipelineConfig;
import com.etl.core.model.PipelineEdge;
import com.etl.core.model.PipelineNode;
import com.etl.core.registry.PluginRegistry;
import com.etl.spi.enums.Role;

import java.util.*;

/**
 * DAG 管道模型 — 持有所有节点和边，执行拓扑排序。
 * 支持从 PipelineConfig（前端画布数据）直接构建。
 */
public class DAGPipeline {
    private final Map<String, DAGNode> nodeMap = new LinkedHashMap<>();
    private final List<DAGEdge> edges = new ArrayList<>();
    private List<List<DAGNode>> levels;

    public void addNode(DAGNode node) {
        nodeMap.put(node.getId(), node);
    }

    public void addEdge(DAGEdge edge) {
        edges.add(edge);
        edge.getSource().getOutgoingEdges().add(edge);
        edge.getTarget().getIncomingEdges().add(edge);
    }

    public DAGNode getNode(String id) { return nodeMap.get(id); }
    public Collection<DAGNode> getNodes() { return nodeMap.values(); }
    public List<DAGEdge> getEdges() { return edges; }
    public int nodeCount() { return nodeMap.size(); }

    /**
     * 从流程配置构建 DAG 管道。
     * 遍历 PipelineConfig 的节点和边，结合插件注册表确定角色和端口约束。
     */
    public static DAGPipeline fromConfig(PipelineConfig config, PluginRegistry registry) {
        DAGPipeline pipeline = new DAGPipeline();

        // 1. 构建节点
        if (config.getNodes() != null) {
            for (PipelineNode pn : config.getNodes()) {
                Role role = resolveRole(pn, registry);
                DAGNode dagNode = new DAGNode(pn.getId(),
                        pn.getDisplayName() != null ? pn.getDisplayName() : pn.getId(), role);
                dagNode.setPluginId(pn.getPluginId());
                dagNode.setConfig(pn.getConfig());

                // 从 manifest 读取端口约束
                if (pn.getPluginId() != null && registry != null) {
                    registry.getManifest(pn.getPluginId()).ifPresent(m -> {
                        if (m.getPorts() != null) {
                            dagNode.setMinInputs(m.getPorts().getMinInputs());
                            dagNode.setMaxInputs(m.getPorts().getMaxInputs());
                            dagNode.setMinOutputs(m.getPorts().getMinOutputs());
                            dagNode.setMaxOutputs(m.getPorts().getMaxOutputs());
                        }
                    });
                }
                pipeline.addNode(dagNode);
            }
        }

        // 2. 构建边
        if (config.getEdges() != null) {
            for (PipelineEdge pe : config.getEdges()) {
                DAGNode source = pipeline.getNode(pe.getSource());
                DAGNode target = pipeline.getNode(pe.getTarget());
                if (source != null && target != null) {
                    pipeline.addEdge(new DAGEdge(pe.getId(), source, target));
                }
            }
        }

        return pipeline;
    }

    /** 解析节点角色：已定型取 manifest.role，未定稿取骨架 role */
    private static Role resolveRole(PipelineNode pn, PluginRegistry registry) {
        if (pn.getPluginId() != null && registry != null) {
            PluginManifest m = registry.getById(pn.getPluginId());
            if (m != null && m.getRoleEnum() != null) {
                return m.getRoleEnum();
            }
        }
        if (pn.getRole() != null) {
            try { return Role.valueOf(pn.getRole().toUpperCase()); } catch (Exception ignored) {}
        }
        return Role.PROCESSOR;
    }

    /** Kahn 拓扑排序 */
    public void topoSort() {
        Map<DAGNode, Integer> inDegree = new HashMap<>();
        for (DAGNode node : nodeMap.values()) {
            inDegree.put(node, 0);
        }
        for (DAGEdge edge : edges) {
            inDegree.merge(edge.getTarget(), 1, Integer::sum);
        }

        levels = new ArrayList<>();
        Queue<DAGNode> queue = new LinkedList<>();
        for (DAGNode node : nodeMap.values()) {
            if (inDegree.get(node) == 0) queue.add(node);
        }

        while (!queue.isEmpty()) {
            List<DAGNode> level = new ArrayList<>(queue);
            levels.add(level);
            queue.clear();

            for (DAGNode node : level) {
                for (DAGEdge edge : node.getOutgoingEdges()) {
                    int newDegree = inDegree.merge(edge.getTarget(), -1, Integer::sum);
                    if (newDegree == 0) queue.add(edge.getTarget());
                }
            }
        }
    }

    public List<List<DAGNode>> getLevels() {
        if (levels == null) topoSort();
        return levels;
    }

    public int getMaxLevelSize() {
        if (levels == null) topoSort();
        return levels.stream().mapToInt(List::size).max().orElse(1);
    }

    public void resetAllStatus() {
        for (DAGNode node : nodeMap.values()) {
            node.setStatus(DAGNode.NodeStatus.PENDING);
        }
    }
}
