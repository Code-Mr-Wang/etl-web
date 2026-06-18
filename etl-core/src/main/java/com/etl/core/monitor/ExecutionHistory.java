package com.etl.core.monitor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 执行历史记录 — 每次管道执行的完整记录。
 */
public class ExecutionHistory {
    private final String pipelineId;
    private final long startTime;
    private final long endTime;
    private final String status;
    private final Map<String, NodeTiming> nodeTimings;

    public ExecutionHistory(String pipelineId, long startTime, long endTime, String status,
                            Map<String, NodeTiming> nodeTimings) {
        this.pipelineId = pipelineId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.nodeTimings = nodeTimings;
    }

    public String getPipelineId() { return pipelineId; }
    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    public long getDurationMs() { return endTime - startTime; }
    public String getStatus() { return status; }
    public Map<String, NodeTiming> getNodeTimings() { return nodeTimings; }

    public static class NodeTiming {
        private final long startMs;
        private final long durationMs;
        private final long rowCount;

        public NodeTiming(long startMs, long durationMs, long rowCount) {
            this.startMs = startMs;
            this.durationMs = durationMs;
            this.rowCount = rowCount;
        }

        public long getStartMs() { return startMs; }
        public long getDurationMs() { return durationMs; }
        public long getRowCount() { return rowCount; }
    }
}
