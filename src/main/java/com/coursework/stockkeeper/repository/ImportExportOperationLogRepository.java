package com.coursework.stockkeeper.repository;

import com.coursework.stockkeeper.entity.ImportExportOperationLog;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImportExportOperationLogRepository extends JpaRepository<ImportExportOperationLog, Long> {

    @EntityGraph(attributePaths = "performedBy")
    List<ImportExportOperationLog> findTop10ByOrderByCreatedAtDesc();
}
