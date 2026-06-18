package com.etl.core.plugin;

import com.etl.spi.annotations.Plugin;
import com.etl.spi.annotations.ConfigField;

/**
 * Groovy 脚本处理器插件 — 使用新注解体系。
 * 旧版: com.etl.plugin.processor.GroovyProcessor
 */
@Plugin(
    id = "groovy-processor",
    displayName = "Groovy脚本处理器",
    description = "使用 Groovy 脚本自定义数据处理逻辑",
    version = "2.0.0",
    role = "PROCESSOR",
    iconKey = "groovy_processor",
    category = "脚本",
    color = "#2196F3",
    minInputs = 1, maxInputs = 1,
    minOutputs = 1, maxOutputs = 1,
    permissions = {"EXEC"}
)
public class GroovyProcessorPlugin implements InputProcessor {

    @ConfigField(label = "Groovy 脚本", type = "TEXT_AREA", required = true,
            placeholder = "// 输入变量: batch (List<Map>)\n// 返回值: List<Map>\nreturn batch.collect { it }",
            group = "basic")
    private String script;

    @Override
    public java.util.List<java.util.Map<String, Object>> process(java.util.List<java.util.Map<String, Object>> batch) throws Exception {
        return batch; // 实际 Groovy 逻辑
    }
}
