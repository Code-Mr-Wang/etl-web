package com.etl.core.executor;

import com.etl.core.meta.PluginManifest;
import com.etl.core.plugin.InputProcessor;
import com.etl.core.plugin.InputSource;
import com.etl.core.plugin.OutputSink;
import com.etl.core.registry.PluginRegistry;
import com.etl.core.security.SecretManager;
import com.etl.core.util.CancellationToken;
import com.etl.core.util.ConfigInjector;
import com.etl.spi.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * DAG 执行器 v3 — 通过反射实例化插件，真正调用 InputSource/InputProcessor/OutputSink 接口。
 *
 * <p>核心流程：</p>
 * <ol>
 *   <li>拓扑排序分层</li>
 *   <li>逐层并发执行，每层内节点并行</li>
 *   <li>单个节点：反射实例化插件 → ConfigInjector 注入配置 → 调用接口方法 → 缓存输出</li>
 *   <li>通过 ExecutionListener 实时回调节点状态和日志（供 WebSocket 推送）</li>
 * </ol>
 */
public class DAGExecutor {
    private static final Logger logger = LoggerFactory.getLogger(DAGExecutor.class);

    private final DAGPipeline pipeline;
    private final PluginRegistry registry;
    private final CancellationToken cancelToken;
    private final ExecutionListener listener;
    private final SecretManager secretManager;
    private final ConfigInjector configInjector;

    private final Map<String, List<Map<String, Object>>> nodeResults = new ConcurrentHashMap<>();

    public DAGExecutor(DAGPipeline pipeline, PluginRegistry registry) {
        this(pipeline, registry, null, null, null);
    }

    public DAGExecutor(DAGPipeline pipeline, PluginRegistry registry,
                       CancellationToken cancelToken, ExecutionListener listener,
                       SecretManager secretManager) {
        this.pipeline = pipeline;
        this.registry = registry;
        this.cancelToken = cancelToken != null ? cancelToken : new CancellationToken();
        this.listener = listener != null ? listener : ExecutionListener.NOOP;
        this.secretManager = secretManager;
        this.configInjector = new ConfigInjector(secretManager);
    }

    public DAGExecutionResult execute() throws Exception {
        pipeline.resetAllStatus();
        nodeResults.clear();

        ExecutorService layerExecutor = Executors.newCachedThreadPool();
        try {
            long startTime = System.currentTimeMillis();
            List<List<DAGNode>> levels = pipeline.getLevels();

            listener.onLog("INFO", String.format("开始执行 DAG: %d 节点, %d 层", pipeline.nodeCount(), levels.size()));

            for (int levelIdx = 0; levelIdx < levels.size(); levelIdx++) {
                cancelToken.throwIfCancelled();
                List<DAGNode> level = levels.get(levelIdx);
                if (level.isEmpty()) continue;

                // 失败传播：上游失败的节点，下游标记为 SKIPPED
                for (DAGNode node : level) {
                    for (DAGEdge edge : node.getIncomingEdges()) {
                        if (edge.getSource().getStatus() == DAGNode.NodeStatus.FAILED) {
                            node.setStatus(DAGNode.NodeStatus.SKIPPED);
                            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.SKIPPED);
                            logger.warn("节点 {} 因前驱失败跳过", node.getName());
                            break;
                        }
                    }
                }

                List<DAGNode> active = level.stream()
                        .filter(n -> n.getStatus() != DAGNode.NodeStatus.SKIPPED)
                        .toList();
                if (active.isEmpty()) continue;

                // 层内并发执行
                List<CompletableFuture<Void>> futures = new ArrayList<>();
                for (DAGNode node : active) {
                    futures.add(CompletableFuture.runAsync(() -> {
                        try {
                            cancelToken.throwIfCancelled();
                            executeNode(node);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            node.setStatus(DAGNode.NodeStatus.FAILED);
                            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.FAILED);
                            listener.onLog("ERROR", "节点 " + node.getName() + " 被取消");
                        } catch (Exception e) {
                            logger.error("节点 {} 执行失败", node.getName(), e);
                            node.setStatus(DAGNode.NodeStatus.FAILED);
                            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.FAILED);
                            listener.onLog("ERROR", "节点 " + node.getName() + " 失败: " + e.getMessage());
                        }
                    }, layerExecutor));
                }

                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get();
            }

            long elapsed = System.currentTimeMillis() - startTime;
            DAGExecutionResult result = buildResult(elapsed);
            listener.onPipelineFinish(result);
            listener.onLog("INFO", String.format("DAG 执行完成, 耗时 %d ms, 总行数 %d", elapsed, result.getTotalRows()));
            return result;

        } finally {
            layerExecutor.shutdown();
            try { layerExecutor.awaitTermination(5, TimeUnit.SECONDS); } catch (InterruptedException e) {
                layerExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    /** 单节点执行 — 按 Role 分发 */
    private void executeNode(DAGNode node) throws Exception {
        cancelToken.throwIfCancelled();

        // 未定稿节点（无 pluginId）跳过
        if (node.getPluginId() == null || node.getPluginId().isEmpty()) {
            node.setStatus(DAGNode.NodeStatus.SKIPPED);
            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.SKIPPED);
            listener.onLog("WARN", "节点 " + node.getName() + " 未定型，跳过执行");
            return;
        }

        node.setStatus(DAGNode.NodeStatus.RUNNING);
        listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.RUNNING);
        listener.onLog("INFO", "执行节点: " + node.getName() + " (插件=" + node.getPluginId() + ")");

        switch (node.getRole()) {
            case SOURCE -> executeSourceNode(node);
            case PROCESSOR -> executeProcessorNode(node);
            case SINK -> executeSinkNode(node);
        }
    }

    /** 反射实例化插件 */
    @SuppressWarnings("unchecked")
    private <T> T instantiatePlugin(DAGNode node, Class<T> interfaceClass) throws Exception {
        PluginManifest manifest = registry.getById(node.getPluginId());
        if (manifest == null) {
            throw new IllegalStateException("插件未找到: " + node.getPluginId());
        }
        String className = manifest.getPluginClass();
        if (className == null || className.isEmpty()) {
            throw new IllegalStateException("插件 " + node.getPluginId() + " 缺少 pluginClass 声明");
        }

        Class<?> clazz = Class.forName(className);
        Object instance = clazz.getDeclaredConstructor().newInstance();

        // 注入配置
        @SuppressWarnings("unchecked")
        Map<String, Object> cfg = (Map<String, Object>) node.getConfig();
        if (cfg != null && !cfg.isEmpty()) {
            configInjector.inject(instance, cfg, manifest);
        }

        if (!interfaceClass.isInstance(instance)) {
            throw new ClassCastException("插件 " + className + " 未实现 " + interfaceClass.getName());
        }
        return (T) instance;
    }

    /** 收集上游数据 */
    private List<Map<String, Object>> collectUpstreamData(DAGNode node) {
        List<DAGEdge> inEdges = node.getIncomingEdges();
        if (inEdges.isEmpty()) return Collections.emptyList();

        if (inEdges.size() >= 2) {
            // 汇聚场景：合并所有上游
            List<Map<String, Object>> merged = new ArrayList<>();
            for (DAGEdge edge : inEdges) {
                List<Map<String, Object>> upstream = nodeResults.get(edge.getSource().getId());
                if (upstream != null) merged.addAll(upstream);
            }
            return merged;
        } else {
            return nodeResults.getOrDefault(inEdges.get(0).getSource().getId(), Collections.emptyList());
        }
    }

    /** 安全获取节点配置 Map */
    @SuppressWarnings("unchecked")
    private Map<String, Object> getNodeConfig(DAGNode node) {
        Object cfg = node.getConfig();
        if (cfg instanceof Map) return (Map<String, Object>) cfg;
        return new LinkedHashMap<>();
    }

    /** 执行 SOURCE 节点 */
    private void executeSourceNode(DAGNode node) throws Exception {
        InputSource source = instantiatePlugin(node, InputSource.class);
        Map<String, Object> config = getNodeConfig(node);

        try {
            source.init(config);
            List<Map<String, Object>> data = source.fetchBatch(1000);
            node.setStatus(DAGNode.NodeStatus.COMPLETED);
            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.COMPLETED);
            nodeResults.put(node.getId(), data != null ? data : Collections.emptyList());
        } finally {
            try { source.close(); } catch (Exception ignored) {}
        }
    }

    /** 执行 PROCESSOR 节点 */
    private void executeProcessorNode(DAGNode node) throws Exception {
        InputProcessor processor = instantiatePlugin(node, InputProcessor.class);
        Map<String, Object> config = getNodeConfig(node);

        try {
            processor.init(config);
            List<Map<String, Object>> input = collectUpstreamData(node);
            List<Map<String, Object>> output = processor.process(input);
            node.setStatus(DAGNode.NodeStatus.COMPLETED);
            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.COMPLETED);
            nodeResults.put(node.getId(), output != null ? output : Collections.emptyList());
        } finally {
            try { processor.close(); } catch (Exception ignored) {}
        }
    }

    /** 执行 SINK 节点 */
    private void executeSinkNode(DAGNode node) throws Exception {
        OutputSink sink = instantiatePlugin(node, OutputSink.class);
        Map<String, Object> config = getNodeConfig(node);

        try {
            sink.init(config);
            List<Map<String, Object>> input = collectUpstreamData(node);
            sink.writeBatch(input);
            sink.finish();
            node.setStatus(DAGNode.NodeStatus.COMPLETED);
            listener.onNodeStatus(node.getId(), node.getName(), DAGNode.NodeStatus.COMPLETED);
            nodeResults.put(node.getId(), Collections.emptyList());
        } finally {
            try { sink.close(); } catch (Exception ignored) {}
        }
    }

    private DAGExecutionResult buildResult(long elapsed) {
        List<Map<String, Object>> finalData = new ArrayList<>();
        Map<String, DAGExecutionResult.NodeStats> stats = new LinkedHashMap<>();

        for (DAGNode node : pipeline.getNodes()) {
            List<Map<String, Object>> data = nodeResults.getOrDefault(node.getId(), Collections.emptyList());
            finalData.addAll(data);
            stats.put(node.getId(), new DAGExecutionResult.NodeStats(
                    data.size(), 0, node.getStatus().name()));
        }

        return new DAGExecutionResult(finalData, finalData.size(), elapsed, stats);
    }
}
