package com.etl.webapp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 数据源实体 —— 可复用的数据源连接配置。
 *
 * <p>保存数据库连接信息（主机、端口、用户名、密码等），
 * 密码在入库时使用 Jasypt 加密存储。</p>
 */
@Entity
@Table(name = "etl_datasource")
public class DataSourceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 数据源名称（用户自定义） */
    @Column(nullable = false, length = 100)
    private String name;

    /** 关联的插件 ID（如 dm-plugin, jdbc-source） */
    @Column(name = "plugin_id", nullable = false, length = 80)
    private String pluginId;

    /** 主机地址 */
    @Column(length = 255)
    private String host;

    /** 端口 */
    @Column(length = 10)
    private String port;

    /** 数据库名/服务名 */
    @Column(name = "database_name", length = 100)
    private String databaseName;

    /** 用户名 */
    @Column(length = 100)
    private String username;

    /** 密码（Jasypt 加密后存储） */
    @Column(length = 512)
    private String password;

    /** 自定义图标标识 */
    @Column(length = 50)
    private String icon;

    /** 描述信息 */
    @Column(length = 500)
    private String description;

    /** 扩展配置（JSON，存储该插件类型特有的额外配置项） */
    @Column(name = "config_json", columnDefinition = "CLOB")
    private String configJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ── Getters & Setters ──

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPluginId() { return pluginId; }
    public void setPluginId(String pluginId) { this.pluginId = pluginId; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public String getPort() { return port; }
    public void setPort(String port) { this.port = port; }

    public String getDatabaseName() { return databaseName; }
    public void setDatabaseName(String databaseName) { this.databaseName = databaseName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getConfigJson() { return configJson; }
    public void setConfigJson(String configJson) { this.configJson = configJson; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
