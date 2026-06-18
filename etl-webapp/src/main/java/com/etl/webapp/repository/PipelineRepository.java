package com.etl.webapp.repository;

import com.etl.webapp.entity.Pipeline;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PipelineRepository extends JpaRepository<Pipeline, Long> {

    /** 按业务 pipelineId 查找 */
    Optional<Pipeline> findByPipelineId(String pipelineId);

    /** 按名称模糊搜索（分页） */
    Page<Pipeline> findByNameContainingIgnoreCase(String name, Pageable pageable);

    /** 按 pipelineId 删除 */
    void deleteByPipelineId(String pipelineId);

    /** 检查 pipelineId 是否存在 */
    boolean existsByPipelineId(String pipelineId);
}
