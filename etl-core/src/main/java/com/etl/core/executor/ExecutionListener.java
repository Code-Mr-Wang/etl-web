package com.etl.core.executor;

/**
 * 执行事件监听器 — 引擎在执行各阶段触发回调，供 WebSocket 层实时推送给前端。
 *
 * <p>这是执行引擎与外层（Web/CLI）解耦的关键：引擎只负责触发事件，
 * 监听器实现负责把事件转发到 WebSocket、日志文件或任何目标。</p>
 */
public interface ExecutionListener {

    /** 节点状态变化：PENDING/RUNNING/COMPLETED/FAILED/SKIPPED */
    default void onNodeStatus(String nodeId, String nodeName, DAGNode.NodeStatus status) {}

    /** 执行日志 */
    default void onLog(String level, String message) {}

    /** 流程开始 */
    default void onPipelineStart(int nodeCount, int levelCount) {}

    /** 流程结束 */
    default void onPipelineFinish(DAGExecutionResult result) {}

    /** 空实现，供不需要监听的场景使用 */
    ExecutionListener NOOP = new ExecutionListener() {};
}
