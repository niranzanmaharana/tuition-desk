package com.tuitiondesk.repository;

import com.tuitiondesk.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE a.tenantId = :tenantId
              AND a.createdAt >= :from
              AND a.createdAt < :to
              AND (:userId IS NULL OR a.createdBy = :userId)
              AND (:entityName IS NULL OR LOWER(a.entityName) = LOWER(:entityName))
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    Page<AuditLog> search(
            @Param("tenantId") Long tenantId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("userId") Long userId,
            @Param("entityName") String entityName,
            Pageable pageable);
}
