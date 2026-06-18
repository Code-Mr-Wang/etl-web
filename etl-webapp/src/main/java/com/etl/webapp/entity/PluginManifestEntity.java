package com.etl.webapp.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 插件元数据表 — 缓存已加载插件的 Manifest 信息。
 * 每次系统启动或插件热加载时更新此表。
 */
@Entity
@Table(name = "etl_plugin_manifest")
public class PluginManifestEntity {

    @Id
    @Column(name = "plugin_id", length = 100)
    private String pluginId;

    @Column(name = "version", length = 50)
    private String version;

    @Column(name = "display_name", length = 200)
    private String displayName;

    @Column(name = "description", length = 2000)
    private String description;

    /** 角色：SOURCE / PROCESSOR / SINK */
    @Column(name = "role", length = 20)
    private String role;

    /** UI 配置（JSON：iconKey, category, color） */
    @Column(name = "ui_config", columnDefinition = "CLOB")
    private String uiConfig;

    /** 端口定义（JSON：minInputs, maxInputs, minOutputs, maxOutputs） */
    @Column(name = "ports", columnDefinition = "CLOB")
    private String ports;

    /** 权限列表（JSON 数组） */
    @Column(name = "permissions", columnDefinition = "CLOB")
    private String permissions;

    /** 配置 Schema（JSON：fields + groups） */
    @Column(name = "config_schema", columnDefinition = "CLOB")
    private String configSchema;

    /** 加载状态：LOADED / FAILED */
    @Column(name = "load_status", length = 20)
    private String loadStatus;

    @Column(name = "loaded_at")
    private LocalDateTime loadedAt;

    // Getters & Setters
    public String getPluginId() { return pluginId; }
    public void setPluginId(String pluginId) { this.pluginId = pluginId; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getUiConfig() { return uiConfig; }
    public void setUiConfig(String uiConfig) { this.uiConfig = uiConfig; }
    public String getPorts() { return ports; }
    public void setPorts(String ports) { this.ports = ports; }
    public String getPermissions() { return permissions; }
    public void setPermissions(String permissions) { this.permissions = permissions; }
    public String getConfigSchema() { return configSchema; }
    public void setConfigSchema(String configSchema) { this.configSchema = configSchema; }
    public String getLoadStatus() { return loadStatus; }
    public void setLoadStatus(String loadStatus) { this.loadStatus = loadStatus; }
    public LocalDateTime getLoadedAt() { return loadedAt; }
    public void setLoadedAt(LocalDateTime loadedAt) { this.loadedAt = loadedAt; }
}
