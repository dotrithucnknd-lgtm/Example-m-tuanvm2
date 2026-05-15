package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.cereal_management.util.ClientIpResolver;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final ClientIpResolver clientIpResolver;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            UserRepository userRepository,
            ClientIpResolver clientIpResolver
    ) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.clientIpResolver = clientIpResolver;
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

    @Transactional
    public Optional<AuditLog> createForCurrentUser(
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            HttpServletRequest request
    ) {
        return createForCurrentUser(
                action,
                entityName,
                entityId,
                oldValue,
                newValue,
                clientIpResolver.resolve(request)
        );
    }

    @Transactional
    public AuditLog createForCurrentUserOrThrow(
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            String ipAddress
    ) {
        return createForCurrentUser(action, entityName, entityId, oldValue, newValue, ipAddress)
                .orElseThrow(() -> new IllegalStateException("Khong the ghi audit log cho nguoi dung hien tai."));
    }

    @Transactional
    public AuditLog createForCurrentUserOrThrow(
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            HttpServletRequest request
    ) {
        return createForCurrentUser(
                action,
                entityName,
                entityId,
                oldValue,
                newValue,
                request
        ).orElseThrow(() -> new IllegalStateException("Khong the ghi audit log cho nguoi dung hien tai."));
    }

    @Transactional
    public Optional<AuditLog> createForUsername(
            String usernameOrEmail,
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            String ipAddress
    ) {
        Optional<Long> userIdOpt = findUserIdByIdentifier(usernameOrEmail);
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

    @Transactional
    public Optional<AuditLog> createForUsername(
            String usernameOrEmail,
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            HttpServletRequest request
    ) {
        return createForUsername(
                usernameOrEmail,
                action,
                entityName,
                entityId,
                oldValue,
                newValue,
                clientIpResolver.resolve(request)
        );
    }

    @Transactional
    public boolean ignoreWarningForCurrentUser(Long auditId) {
        if (auditId == null) {
            return false;
        }
        Optional<Long> userIdOpt = getCurrentUserId();
        if (userIdOpt.isEmpty()) {
            return false;
        }
        return ignoreWarning(auditId, userIdOpt.get());
    }

    @Transactional
    public boolean ignoreWarning(Long auditId, Long ignoredByUserId) {
        if (auditId == null || ignoredByUserId == null) {
            return false;
        }
        Optional<AuditLog> logOpt = auditLogRepository.findById(auditId);
        if (logOpt.isEmpty()) {
            return false;
        }
        AuditLog log = logOpt.get();
        if (!hasWarning(log)) {
            return false;
        }
        if (Boolean.TRUE.equals(log.getWarningIgnored())) {
            return true;
        }
        log.setWarningIgnored(Boolean.TRUE);
        log.setWarningIgnoredBy(ignoredByUserId);
        log.setWarningIgnoredAt(LocalDateTime.now());
        auditLogRepository.save(log);
        return true;
    }

    private Optional<Long> getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }

        return findUserIdByIdentifier(authentication.getName());
    }

    private Optional<Long> findUserIdByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String normalized = identifier.trim();
        Optional<User> byEmail = userRepository.findByEmailIgnoreCase(normalized);
        if (byEmail.isPresent()) {
            return Optional.ofNullable(byEmail.get().getUserId());
        }
        return userRepository.findByUsernameIgnoreCase(normalized).map(User::getUserId);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean hasWarning(AuditLog log) {
        if (log == null) {
            return false;
        }
        String oldValue = log.getOldValue() == null ? "" : log.getOldValue().toLowerCase();
        String newValue = log.getNewValue() == null ? "" : log.getNewValue().toLowerCase();
        return oldValue.contains("warning=") || newValue.contains("warning=");
    }
}
