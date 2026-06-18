package com.etl.core.plugin;

import org.pf4j.ExtensionPoint;
import java.util.List;
import java.util.Map;

/** 数据输出接口 — 从旧架构迁移 */
public interface OutputSink extends ExtensionPoint {
    void init(Map<String, Object> config) throws Exception;
    void writeBatch(List<Map<String, Object>> batch) throws Exception;
    default void writeBatchToSheet(String sheetName, List<Map<String, Object>> batch, List<String> columns) throws Exception {
        writeBatch(batch);
    }
    void finish() throws Exception;
    void close() throws Exception;
    default void switchToSheet(String sheetName, List<String> columns) throws Exception { /* no-op */ }
}
