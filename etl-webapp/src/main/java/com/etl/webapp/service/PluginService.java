package com.etl.webapp.service;

import com.etl.core.meta.PluginManifest;
import com.etl.core.registry.PluginRegistry;
import com.etl.spi.enums.Role;
import com.etl.webapp.entity.PluginManifestEntity;
import com.etl.webapp.repository.PluginManifestRepository;
import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 插件服务 — 封装插件查询和缓存同步逻辑。
 */
@Service
public class PluginService {

    private static final Logger log = LoggerFactory.getLogger(PluginService.class);
    private static final Gson gson = new Gson();

    @Autowired
    private PluginRegistry pluginRegistry;

    @Autowired
    private PluginManifestRepository manifestRepository;

    /** 获取所有插件列表 */
    public List<PluginManifest> getAllPlugins() {
        return pluginRegistry.getAllManifests();
    }

    /** 按角色获取插件列表 */
    public List<PluginManifest> getPluginsByRole(Role role) {
        return pluginRegistry.getManifestsByRole(role);
    }

    /** 获取单个插件的完整 Manifest */
    public PluginManifest getPluginManifest(String pluginId) {
        return pluginRegistry.getById(pluginId);
    }

    /** 同步插件注册表到数据库缓存 */
    public void syncToDatabase() {
        List<PluginManifest> manifests = pluginRegistry.getAllManifests();
        for (PluginManifest m : manifests) {
            try {
                PluginManifestEntity entity = manifestRepository.findById(m.getId())
                        .orElse(new PluginManifestEntity());

                entity.setPluginId(m.getId());
                entity.setVersion(m.getVersion());
                entity.setDisplayName(m.getDisplayName());
                entity.setDescription(m.getDescription());
                entity.setRole(m.getRole());

                // 序列化 JSON 子结构
                if (m.getUi() != null) entity.setUiConfig(gson.toJson(m.getUi()));
                if (m.getPorts() != null) entity.setPorts(gson.toJson(m.getPorts()));
                if (m.getPermissions() != null) entity.setPermissions(gson.toJson(m.getPermissions()));
                if (m.getConfigSchema() != null) entity.setConfigSchema(gson.toJson(m.getConfigSchema()));

                entity.setLoadStatus("LOADED");
                entity.setLoadedAt(LocalDateTime.now());

                manifestRepository.save(entity);
            } catch (Exception e) {
                log.error("同步插件 {} 到数据库失败: {}", m.getId(), e.getMessage());
            }
        }
        log.info("插件元数据同步完成，共 {} 个插件", manifests.size());
    }
}
