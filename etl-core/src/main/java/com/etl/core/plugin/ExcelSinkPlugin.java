package com.etl.core.plugin;

import com.etl.spi.annotations.Plugin;
import com.etl.spi.annotations.ConfigField;

/**
 * Excel 输出插件 — 使用新注解体系。
 * 旧版: com.etl.plugin.sink.ExcelSink
 */
@Plugin(
    id = "excel-sink",
    displayName = "Excel输出",
    description = "将结果写入 Excel (.xlsx) 文件",
    version = "2.0.0",
    role = "SINK",
    iconKey = "excel_sink",
    category = "文件",
    color = "#F44336",
    minInputs = 1, maxInputs = 1,
    minOutputs = 0, maxOutputs = 0,
    permissions = {"FILE_WRITE"}
)
public class ExcelSinkPlugin implements OutputSink {

    @ConfigField(label = "输出路径", type = "STRING", required = true,
            placeholder = "output/result.xlsx", group = "basic")
    private String outputPath;

    @ConfigField(label = "Sheet名称", type = "STRING", defaultValue = "Sheet1",
            group = "basic")
    private String sheetName;

    @ConfigField(label = "包含表头", type = "BOOLEAN", defaultValue = "true",
            group = "advanced")
    private boolean includeHeader;

    private java.util.Map<String, Object> config;

    @Override
    public void init(java.util.Map<String, Object> config) throws Exception {
        this.config = config;
    }

    @Override
    public void writeBatch(java.util.List<java.util.Map<String, Object>> batch) throws Exception {
        // 实际 Excel 写入逻辑
    }

    @Override
    public void finish() throws Exception {}

    @Override
    public void close() throws Exception {}
}
