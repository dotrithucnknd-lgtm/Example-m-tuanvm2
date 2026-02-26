package com.cereal_management.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.NotificationAssignment;

public interface NotificationAssignmentRepository extends JpaRepository<NotificationAssignment, Long> {
    List<NotificationAssignment> findByNotificationIdIn(Collection<Long> notificationIds);
}
