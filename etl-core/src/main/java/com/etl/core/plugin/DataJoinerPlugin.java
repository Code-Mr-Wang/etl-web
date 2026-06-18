package com.etl.core.plugin;

import com.etl.spi.annotations.Plugin;
import com.etl.spi.annotations.ConfigField;

/**
 * 数据汇聚器插件 — 多输入合并处理器。
 * minInputs=2 实现汇聚器特性，无需特殊枚举。
 * 旧版: com.etl.plugin.processor 中的汇聚逻辑（原 JOIN_NODE）
 */
@Plugin(
    id = "data-joiner",
    displayName = "数据汇聚器",
    description = "合并多个上游数据流（UNION ALL / JOIN）",
    version = "2.0.0",
    role = "PROCESSOR",
    iconKey = "data_joiner",
    category = "汇聚",
    color = "#FF9800",
    minInputs = 2, maxInputs = -1,   // ★ 汇聚器特征：minInputs=2
    minOutputs = 1, maxOutputs = 1
)
public class DataJoinerPlugin implements InputProcessor {

    @ConfigField(label = "合并模式", type = "ENUM", required = true,
            options = "[{\"label\":\"UNION ALL (纵向合并)\",\"value\":\"union\"},{\"label\":\"JOIN (横向合并)\",\"value\":\"join\"}]",
            group = "basic")
    private String mode;

    @ConfigField(label = "JOIN 条件键", type = "STRING",
            placeholder = "id", dependsOn = "mode", dependsOperator = "eq", dependsValue = "join",
            group = "join_config")
    private String joinKey;

    @Override
    public java.util.List<java.util.Map<String, Object>> process(java.util.List<java.util.Map<String, Object>> batch) throws Exception {
        return batch; // 实际汇聚逻辑
    }
}
