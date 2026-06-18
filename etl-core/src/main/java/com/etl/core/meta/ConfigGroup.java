package com.etl.core.meta;

/**
 * 配置分组定义 — 字段分组的显示元数据。
 * 对应 plugin-manifest.json 中 configSchema.groups 的每一项。
 */
public class ConfigGroup {
    private String name;
    private String label;
    private boolean collapsed;
    private String description;

    public ConfigGroup() {}

    public ConfigGroup(String name, String label) {
        this.name = name;
        this.label = label;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public boolean isCollapsed() { return collapsed; }
    public void setCollapsed(boolean collapsed) { this.collapsed = collapsed; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
