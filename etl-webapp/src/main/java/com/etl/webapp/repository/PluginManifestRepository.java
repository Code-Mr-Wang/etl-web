package com.etl.webapp.repository;

import com.etl.webapp.entity.PluginManifestEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PluginManifestRepository extends JpaRepository<PluginManifestEntity, String> {

    /** 按角色筛选 */
    List<PluginManifestEntity> findByRoleIgnoreCase(String role);

    /** 按 pluginId 查找 */
    Optional<PluginManifestEntity> findByPluginId(String pluginId);
}
