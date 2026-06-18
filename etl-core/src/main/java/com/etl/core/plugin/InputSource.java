package com.etl.core.plugin;

import org.pf4j.ExtensionPoint;
import java.util.List;
import java.util.Map;

/** 输入数据源接口 — 从旧架构迁移 */
public interface InputSource extends ExtensionPoint {
    void init(Map<String, Object> config) throws Exception;
    List<Map<String, Object>> fetchBatch(int batchSize) throws Exception;
    void close() throws Exception;
}
