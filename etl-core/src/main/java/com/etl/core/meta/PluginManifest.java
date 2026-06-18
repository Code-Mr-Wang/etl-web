package com.etl.core.meta;

import java.util.List;
import java.util.Map;

/**
 * 插件 Manifest 数据模型 — 对应 plugin-manifest.json 的完整反序列化结构。
 * 严格按照文档 3.2 节 JSON Schema 定义。
 */
public class PluginManifest {

    private String id;
    private String version;
    private String displayName;
    private String description;
    private String role;           // SOURCE / PROCESSOR / SINK
    private List<String> roles;    // 多角色声明（如 ["SOURCE","SINK"]），双角色插件使用
    private String pluginClass;    // ★ 插件实现类全限定名（运行时反射实例化用）
    private Ui ui;
    private PortDef ports;
    private List<String> permissions;
    private List<String> dependencies;
    private ConfigSchema configSchema;
    private Migration migration;

    // ── 内部类 ──

    public static class Ui {
        private String iconKey;
        private String category;
        private String color;

        public String getIconKey() { return iconKey; }
        public void setIconKey(String iconKey) { this.iconKey = iconKey; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
    }

    public static class ConfigSchema {
        private List<FieldDef> fields;
        private List<ConfigGroup> groups;

        public List<FieldDef> getFields() { return fields; }
        public void setFields(List<FieldDef> fields) { this.fields = fields; }
        public List<ConfigGroup> getGroups() { return groups; }
        public void setGroups(List<ConfigGroup> groups) { this.groups = groups; }
    }

    public static class Migration {
        private String fromVersion;
        private String toVersion;
        private String migratorClass;

        public String getFromVersion() { return fromVersion; }
        public void setFromVersion(String fromVersion) { this.fromVersion = fromVersion; }
        public String getToVersion() { return toVersion; }
        public void setToVersion(String toVersion) { this.toVersion = toVersion; }
        public String getMigratorClass() { return migratorClass; }
        public void setMigratorClass(String migratorClass) { this.migratorClass = migratorClass; }
    }

    // ── Getters / Setters ──

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public String getPluginClass() { return pluginClass; }
    public void setPluginClass(String pluginClass) { this.pluginClass = pluginClass; }
    public Ui getUi() { return ui; }
    public void setUi(Ui ui) { this.ui = ui; }
    public PortDef getPorts() { return ports; }
    public void setPorts(PortDef ports) { this.ports = ports; }
    public List<String> getPermissions() { return permissions; }
    public void setPermissions(List<String> permissions) { this.permissions = permissions; }
    public List<String> getDependencies() { return dependencies; }
    public void setDependencies(List<String> dependencies) { this.dependencies = dependencies; }
    public ConfigSchema getConfigSchema() { return configSchema; }
    public void setConfigSchema(ConfigSchema configSchema) { this.configSchema = configSchema; }
    public Migration getMigration() { return migration; }
    public void setMigration(Migration migration) { this.migration = migration; }

    /** 便捷方法：获取角色枚举 */
    public com.etl.spi.enums.Role getRoleEnum() {
        if (role == null || role.isEmpty()) return null;
        try {
            return com.etl.spi.enums.Role.valueOf(role.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
