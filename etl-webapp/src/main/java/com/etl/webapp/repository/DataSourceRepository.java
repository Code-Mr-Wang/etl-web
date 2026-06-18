package com.etl.webapp.repository;

import com.etl.webapp.entity.DataSourceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 数据源 Repository
 */
@Repository
public interface DataSourceRepository extends JpaRepository<DataSourceEntity, Long> {

    /** 按名称模糊搜索（分页） */
    Page<DataSourceEntity> findByNameContainingIgnoreCase(String name, Pageable pageable);

    /** 按插件类型查询 */
    List<DataSourceEntity> findByPluginId(String pluginId);
}
