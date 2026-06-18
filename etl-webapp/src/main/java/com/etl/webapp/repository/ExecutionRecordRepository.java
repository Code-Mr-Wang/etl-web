package com.etl.webapp.repository;

import com.etl.webapp.entity.ExecutionRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExecutionRecordRepository extends JpaRepository<ExecutionRecord, Long> {

    Optional<ExecutionRecord> findByExecutionId(String executionId);

    /** 按流程 ID 查询执行历史（按时间倒序） */
    List<ExecutionRecord> findByPipelineIdOrderByStartTimeDesc(String pipelineId);

    /** 按流程 ID 分页查询 */
    Page<ExecutionRecord> findByPipelineIdOrderByStartTimeDesc(String pipelineId, Pageable pageable);
}
