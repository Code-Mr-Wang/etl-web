package com.etl.core.executor;

import java.util.List;
import java.util.Map;

/**
 * DAG 执行结果 — 包含最终数据和统计信息。
 */
public class DAGExecutionResult {
    private final List<Map<String, Object>> finalData;
    private final long totalRows;
    private final long elapsedMs;
    private final Map<String, NodeStats> nodeStats;

    public DAGExecutionResult(List<Map<String, Object>> finalData, long totalRows, long elapsedMs,
                               Map<String, NodeStats> nodeStats) {
        this.finalData = finalData;
        this.totalRows = totalRows;
        this.elapsedMs = elapsedMs;
        this.nodeStats = nodeStats;
    }

    public List<Map<String, Object>> getFinalData() { return finalData; }
    public long getTotalRows() { return totalRows; }
    public long getElapsedMs() { return elapsedMs; }
    public Map<String, NodeStats> getNodeStats() { return nodeStats; }

    public static class NodeStats {
        private final long rowCount;
        private final long timeMs;
        private final String status;

        public NodeStats(long rowCount, long timeMs, String status) {
            this.rowCount = rowCount;
            this.timeMs = timeMs;
            this.status = status;
        }

        public long getRowCount() { return rowCount; }
        public long getTimeMs() { return timeMs; }
        public String getStatus() { return status; }
    }
}
