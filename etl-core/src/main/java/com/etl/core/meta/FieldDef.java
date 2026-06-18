package com.etl.core.meta;

import java.util.List;
import java.util.Map;

/**
 * 配置字段定义 — 动态配置面板的单个字段元数据。
 * 对应 plugin-manifest.json 中 configSchema.fields 的每一项。
 */
public class FieldDef {
    private String name;
    private String label;
    private String type;           // STRING / INTEGER / NUMBER / BOOLEAN / PASSWORD / TEXT_AREA / ENUM
    private boolean required;
    private Object defaultValue;
    private String placeholder;
    private String group;          // ★ 分组名
    private Map<String, Object> validation;
    private List<Map<String, String>> options;
    private String optionsProvider;
    private ConditionalRule conditional;  // ★ 条件联动
    private boolean secretKey;            // ★ 敏感字段

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public Object getDefaultValue() { return defaultValue; }
    public void setDefaultValue(Object defaultValue) { this.defaultValue = defaultValue; }
    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String placeholder) { this.placeholder = placeholder; }
    public String getGroup() { return group; }
    public void setGroup(String group) { this.group = group; }
    public Map<String, Object> getValidation() { return validation; }
    public void setValidation(Map<String, Object> validation) { this.validation = validation; }
    public List<Map<String, String>> getOptions() { return options; }
    public void setOptions(List<Map<String, String>> options) { this.options = options; }
    public String getOptionsProvider() { return optionsProvider; }
    public void setOptionsProvider(String optionsProvider) { this.optionsProvider = optionsProvider; }
    public ConditionalRule getConditional() { return conditional; }
    public void setConditional(ConditionalRule conditional) { this.conditional = conditional; }
    public boolean isSecretKey() { return secretKey; }
    public void setSecretKey(boolean secretKey) { this.secretKey = secretKey; }
}
