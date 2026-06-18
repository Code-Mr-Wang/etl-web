package com.etl.core.plugin;

import com.etl.spi.annotations.Plugin;
import com.etl.spi.annotations.ConfigField;

/**
 * JDBC 数据源插件 — 使用新注解体系声明元数据。
 * 旧版: com.etl.plugin.source.JdbcSource
 */
@Plugin(
    id = "jdbc-source",
    displayName = "JDBC数据源",
    description = "从关系数据库（达梦/MySQL/H2等）读取数据",
    version = "2.0.0",
    role = "SOURCE",
    iconKey = "jdbc_source",
    category = "数据库",
    color = "#4CAF50",
    minInputs = 0, maxInputs = 0,
    minOutputs = 1, maxOutputs = 1,
    permissions = {"JDBC"}
)
public class JdbcSourcePlugin implements InputSource {

    @ConfigField(label = "数据库名", type = "ENUM", required = true,
            options = "[{\"label\":\"H2\",\"value\":\"h2\"},{\"label\":\"MySQL\",\"value\":\"mysql\"},{\"label\":\"达梦\",\"value\":\"dm\"}]",
            group = "basic")
    private String dbType;

    @ConfigField(label = "SQL查询", type = "TEXT_AREA", required = true,
            placeholder = "SELECT * FROM table_name", group = "basic")
    private String sql;

    @ConfigField(label = "批次大小", type = "INTEGER", defaultValue = "1000",
            group = "advanced")
    private int batchSize;

    @ConfigField(label = "超时时间(秒)", type = "INTEGER", defaultValue = "30",
            group = "advanced")
    private int timeout;

    private java.util.Map<String, Object> config;

    @Override
    public void init(java.util.Map<String, Object> config) throws Exception {
        this.config = config;
    }

    @Override
    public java.util.List<java.util.Map<String, Object>> fetchBatch(int batchSize) throws Exception {
        return java.util.Collections.emptyList(); // 实际 JDBC 逻辑
    }

    @Override
    public void close() throws Exception {}
}
