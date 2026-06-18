package com.etl.core.migrator;

/**
 * 配置迁移接口 — 当插件版本升级时，迁移旧配置到新格式。
 */
public interface ConfigMigrator {
    boolean canMigrate(String fromVersion, String toVersion);
    String migrate(String configJson) throws Exception;
}
