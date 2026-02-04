package com.cereal_management.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.NotificationType;
import com.cereal_management.model.SystemAlert;

public interface SystemAlertRepository
        extends JpaRepository<SystemAlert, Long> {

    List<SystemAlert> findByCreatedAtBetween(
            LocalDateTime from,
            LocalDateTime to
    );

    List<SystemAlert> findByTypeAndCreatedAtBetween(
            NotificationType type,
            LocalDateTime from,
            LocalDateTime to
    );
}
