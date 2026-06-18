package com.etl.webapp.service;

import com.etl.core.executor.*;
import com.etl.core.model.PipelineConfig;
import com.etl.core.registry.PluginRegistry;
import com.etl.core.security.SecretManager;
import com.etl.core.util.CancellationToken;
import com.etl.webapp.entity.ExecutionRecord;
import com.etl.webapp.repository.ExecutionRecordRepository;
import com.etl.webapp.websocket.ExecutionWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 执行引擎 — 串联 pipelineId → PipelineConfig → DAGExecutor → WebSocket 推送 → 持久化。
 */
@Service
public class ExecutionEngine {

    private static final Logger log = LoggerFactory.getLogger(ExecutionEngine.class);

    /** 活跃的执行令牌，支持取消 */
    private final Map<String, CancellationToken> activeTokens = new ConcurrentHashMap<>();

    /** 专用线程池，避免阻塞 ForkJoinPool.commonPool() */
    private final ExecutorService executorService = Executors.newCachedThreadPool(new ThreadFactory() {
        private final AtomicInteger counter = new AtomicInteger(1);
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "etl-exec-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    });

    @Autowired
    private PluginRegistry pluginRegistry;

    @Autowired
    private PipelineService pipelineService;

    @Autowired
    private ExecutionWebSocketHandler wsHandler;

    @Autowired
    private ExecutionRecordRepository executionRecordRepository;

    @Autowired
    private SecretManager secretManager;

    /**
     * 异步触发执行，返回执行 ID。
     */
    public String execute(String pipelineId, String triggerUser) {
        // 1. 加载流程配置
        PipelineConfig config = pipelineService.getPipeline(pipelineId);

        // 2. 校验
        if (config.hasDraftNode()) {
            throw new IllegalStateException("流程包含未定稿节点，请先完成所有节点的类型选择");
        }
        if (config.getNodes() == null || config.getNodes().isEmpty()) {
            throw new IllegalStateException("流程没有节点，请先添加节点");
        }

        // 3. 生成执行 ID
        String executionId = UUID.randomUUID().toString();
        CancellationToken token = new CancellationToken();
        activeTokens.put(executionId, token);

        // 4. 创建持久化记录
        ExecutionRecord record = new ExecutionRecord();
        record.setExecutionId(executionId);
        record.setPipelineId(pipelineId);
        record.setTriggerUser(triggerUser != null ? triggerUser : "system");
        record.setStartTime(LocalDateTime.now());
        record.setStatus("RUNNING");
        executionRecordRepository.save(record);

        // 5. 创建监听器（自动转发到 WebSocket）
        ExecutionListener listener = wsHandler.createListener(executionId);

        // 6. 异步执行（使用专用线程池，避免阻塞 ForkJoinPool）
        CompletableFuture.runAsync(() -> {
            // 注册当前线程以支持取消中断
            token.registerThread(Thread.currentThread());
            try {
                listener.onPipelineStart(config.getNodes().size(), 0);
                updateStatus(executionId, "RUNNING");

                // 构建 DAG 并执行
                DAGPipeline dagPipeline = DAGPipeline.fromConfig(config, pluginRegistry);
                DAGExecutor executor = new DAGExecutor(dagPipeline, pluginRegistry, token, listener, secretManager);
                DAGExecutionResult result = executor.execute();

                // 持久化执行结果
                updateResult(executionId, "SUCCESS", result.getTotalRows(), result.getElapsedMs(), null);
                log.info("执行完成: {}, 总行数={}, 耗时={}ms", executionId, result.getTotalRows(), result.getElapsedMs());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                updateResult(executionId, "CANCELLED", 0, 0, "用户取消执行");
            } catch (Exception e) {
                log.error("执行失败: {}", executionId, e);
                updateResult(executionId, "FAILED", 0, 0, e.getMessage());
                listener.onLog("ERROR", "执行失败: " + e.getMessage());
            } finally {
                token.clearThread(Thread.currentThread());
                activeTokens.remove(executionId);
            }
        }, executorService);

        return executionId;
    }

    /** 取消执行 */
    public void cancel(String executionId) {
        CancellationToken token = activeTokens.get(executionId);
        if (token == null) {
            throw new com.etl.webapp.common.GlobalExceptionHandler.NotFoundException("执行不存在或已结束: " + executionId);
        }
        token.cancel();
        updateStatus(executionId, "CANCELLED");
        log.info("执行已取消: {}", executionId);
    }

    /** 获取执行状态 */
    public ExecutionRecord getStatus(String executionId) {
        return executionRecordRepository.findByExecutionId(executionId)
                .orElseThrow(() -> new com.etl.webapp.common.GlobalExceptionHandler.NotFoundException("执行不存在: " + executionId));
    }

    /** 获取执行日志 */
    public ExecutionRecord getLog(String executionId) {
        return getStatus(executionId);
    }

    // ── 内部 ──

    private void updateStatus(String executionId, String status) {
        executionRecordRepository.findByExecutionId(executionId).ifPresent(record -> {
            record.setStatus(status);
            if ("CANCELLED".equals(status) || "FAILED".equals(status) || "SUCCESS".equals(status)) {
                record.setEndTime(LocalDateTime.now());
            }
            executionRecordRepository.save(record);
        });
    }

    private void updateResult(String executionId, String status, long totalRows, long elapsedMs, String errorMessage) {
        executionRecordRepository.findByExecutionId(executionId).ifPresent(record -> {
            record.setStatus(status);
            record.setEndTime(LocalDateTime.now());
            record.setTotalRows(totalRows);
            record.setElapsedMs(elapsedMs);
            record.setErrorMessage(errorMessage);
            executionRecordRepository.save(record);
        });
    }
}
