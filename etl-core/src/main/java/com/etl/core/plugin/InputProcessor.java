package com.etl.core.plugin;

import org.pf4j.ExtensionPoint;
import java.util.List;
import java.util.Map;

/** 数据处理器接口 — 从旧架构迁移 */
public interface InputProcessor extends ExtensionPoint {
    default void init(Map<String, Object> config) throws Exception {}
    List<Map<String, Object>> process(List<Map<String, Object>> batch) throws Exception;
    default void close() throws Exception {}
    default String getOutputPath() { return null; }
}
