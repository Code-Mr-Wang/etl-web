package com.etl.webapp.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 执行历史表 — 记录每次流程执行的详细信息。
 */
@Entity
@Table(name = "etl_execution_history")
public class ExecutionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "execution_id", unique = true, nullable = false, length = 64)
    private String executionId;

    @Column(name = "pipeline_id", nullable = false, length = 64)
    private String pipelineId;

    @Column(name = "trigger_user", length = 100)
    private String triggerUser;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    /** 执行状态：PENDING / RUNNING / SUCCESS / FAILED / CANCELLED */
    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "total_rows")
    private Long totalRows;

    @Column(name = "elapsed_ms")
    private Long elapsedMs;

    /** 错误信息 */
    @Column(name = "error_message", length = 4000)
    private String errorMessage;

    /** 执行日志（完整日志，可选持久化） */
    @Column(name = "execution_log", columnDefinition = "CLOB")
    private String executionLog;

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getExecutionId() { return executionId; }
    public void setExecutionId(String executionId) { this.executionId = executionId; }
    public String getPipelineId() { return pipelineId; }
    public void setPipelineId(String pipelineId) { this.pipelineId = pipelineId; }
    public String getTriggerUser() { return triggerUser; }
    public void setTriggerUser(String triggerUser) { this.triggerUser = triggerUser; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getTotalRows() { return totalRows; }
    public void setTotalRows(Long totalRows) { this.totalRows = totalRows; }
    public Long getElapsedMs() { return elapsedMs; }
    public void setElapsedMs(Long elapsedMs) { this.elapsedMs = elapsedMs; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getExecutionLog() { return executionLog; }
    public void setExecutionLog(String executionLog) { this.executionLog = executionLog; }
}
