package com.cereal_management.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("""
        SELECT n FROM Notification n
        WHERE (:type IS NULL OR n.type = :type)
          AND (:fromDate IS NULL OR CAST(n.createdAt AS date) >= :fromDate)
          AND (:toDate IS NULL OR CAST(n.createdAt AS date) <= :toDate)
          AND (:status IS NULL OR n.status = :status)
          AND (
               n.targetRole IS NULL
               OR n.targetRole = ''
               OR n.targetRole = 'ALL'
               OR n.targetRole IN :roles
          )
        ORDER BY n.createdAt DESC
    """)
    List<Notification> filterForRoles(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("type") NotificationType type,
            @Param("status") String status,
            @Param("roles") List<String> roles
    );

    boolean existsByTypeAndTitleAndCreatedAtAfter(
            NotificationType type,
            String title,
            LocalDateTime createdAt
    );

    boolean existsByDigestKeyAndCreatedAtAfter(String digestKey, LocalDateTime createdAt);
}
