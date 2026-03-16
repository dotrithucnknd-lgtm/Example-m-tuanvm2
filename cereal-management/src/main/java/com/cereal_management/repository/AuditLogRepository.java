package com.cereal_management.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cereal_management.model.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:logDate IS NULL OR CAST(a.createdAt AS date) = :logDate)
              AND (:fromDate IS NULL OR CAST(a.createdAt AS date) >= :fromDate)
              AND (:toDate IS NULL OR CAST(a.createdAt AS date) <= :toDate)
              AND (:userId IS NULL OR a.userId = :userId)
              AND (:action IS NULL OR LOWER(a.action) LIKE LOWER(CONCAT('%', :action, '%')))
              AND (:entityName IS NULL OR LOWER(a.entityName) LIKE LOWER(CONCAT('%', :entityName, '%')))
              AND (:warningOnly = false
                   OR ((LOWER(COALESCE(a.oldValue, '')) LIKE '%warning=%'
                        OR LOWER(COALESCE(a.newValue, '')) LIKE '%warning=%')
                       AND (a.warningIgnored = false OR a.warningIgnored IS NULL)))
            ORDER BY a.createdAt DESC
            """)
    List<AuditLog> filter(
            @Param("logDate") LocalDate logDate,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("userId") Long userId,
            @Param("action") String action,
            @Param("entityName") String entityName,
            @Param("warningOnly") boolean warningOnly
    );

    List<AuditLog> findTop100ByEntityNameAndEntityIdOrderByCreatedAtDesc(String entityName, Long entityId);

    @Query("""
            SELECT COUNT(a) FROM AuditLog a
            WHERE (LOWER(COALESCE(a.oldValue, '')) LIKE '%warning=%'
               OR LOWER(COALESCE(a.newValue, '')) LIKE '%warning=%')
              AND (a.warningIgnored = false OR a.warningIgnored IS NULL)
            """)
    long countActiveWarnings();
}
