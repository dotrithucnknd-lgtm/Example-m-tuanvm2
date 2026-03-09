package com.cereal_management.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.AuditLog;
import com.cereal_management.model.User;
import com.cereal_management.repository.AuditLogRepository;
import com.cereal_management.repository.UserRepository;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    public List<AuditLog> getAuditLogs(
            LocalDate logDate,
            LocalDate fromDate,
            LocalDate toDate,
            Long userId,
            String action,
            String entityName,
            boolean warningOnly
    ) {
        return auditLogRepository.filter(
                logDate,
                fromDate,
                toDate,
                userId,
                normalize(action),
                normalize(entityName),
                warningOnly
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getEntityLogs(String entityName, Long entityId, int limit) {
        if (entityName == null || entityName.isBlank() || entityId == null) {
            return List.of();
        }
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return auditLogRepository
                .findTop100ByEntityNameAndEntityIdOrderByCreatedAtDesc(entityName.trim(), entityId)
                .stream()
                .limit(safeLimit)
                .toList();
    }

    @Transactional
    public AuditLog create(
            Long userId,
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            String ipAddress
    ) {
        AuditLog auditLog = new AuditLog(
                userId,
                action,
                entityName,
                entityId,
                oldValue,
                newValue,
                ipAddress
        );
        return auditLogRepository.save(auditLog);
    }

    @Transactional
    public Optional<AuditLog> createForCurrentUser(
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            String ipAddress
    ) {
        Optional<Long> userIdOpt = getCurrentUserId();
        if (userIdOpt.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(create(
                userIdOpt.get(),
                action,
                entityName,
                entityId,
                oldValue,
                newValue,
                ipAddress
        ));
    }

    private Optional<Long> getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }

        String principalName = authentication.getName();
        if (principalName == null || principalName.isBlank()) {
            return Optional.empty();
        }

        Optional<User> byEmail = userRepository.findByEmailIgnoreCase(principalName);
        if (byEmail.isPresent()) {
            return Optional.ofNullable(byEmail.get().getUserId());
        }

        return userRepository.findByUsername(principalName).map(User::getUserId);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
