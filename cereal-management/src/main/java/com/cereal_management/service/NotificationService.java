package com.cereal_management.service;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.NotificationView;
import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.model.User;
import com.cereal_management.repository.AuditLogRepository;
import com.cereal_management.repository.NotificationRepository;
import com.cereal_management.repository.UserRepository;

@Service
public class NotificationService {

    private static final String WEATHER_ALERT_TITLE = "Cảnh báo thời tiết";
    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_READ = "READ";
    private static final String STATUS_PROCESSED = "PROCESSED";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_MANAGER = "WAREHOUSE_MANAGER";
    private static final String ROLE_STAFF = "WAREHOUSE_STAFF";

    public enum DigestMode {
        NONE,
        DAILY,
        WEEKLY
    }

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public List<Notification> getNotifications(
            LocalDate fromDate,
            LocalDate toDate,
            NotificationType type
    ) {
        return notificationRepository.filterForRoles(fromDate, toDate, type, null, resolveRoleFilters());
    }

    public List<NotificationView> getNotificationViews(
            LocalDate fromDate,
            LocalDate toDate,
            NotificationType type,
            String keyword,
            String status
    ) {
        List<Notification> all = notificationRepository.filterForRoles(
                fromDate,
                toDate,
                type,
                normalize(status),
                resolveRoleFilters()
        );
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedKeyword = normalize(keyword);

        return all.stream()
                .filter(notification -> !isLegacyAssignmentNotification(notification))
                .map(NotificationView::new)
                .filter(view -> matchesKeyword(view, normalizedKeyword))
                .sorted(Comparator.comparing((NotificationView v) -> v.getNotification().getCreatedAt()).reversed())
                .toList();
    }

    @Transactional
    public Notification createNotification(String title, String content, NotificationType type) {
        Notification notification = new Notification(title, content, type);
        return notificationRepository.save(notification);
    }

    @Transactional
    public Notification createNotification(
            String title,
            String content,
            NotificationType type,
            String targetRole,
            String digestKey,
            String sourceType,
            Long sourceId
    ) {
        Notification notification = new Notification(title, content, type, targetRole, digestKey, sourceType, sourceId);
        return notificationRepository.save(notification);
    }

    @Transactional
    public Notification createWeatherAlert(double humidity, String weatherCondition) {
        String content = String.format(
                "Cảnh báo: Độ ẩm hiện tại là %.1f%% và có %s. "
                        + "Điều kiện này có thể ảnh hưởng đến chất lượng hàng hóa trong kho. "
                        + "Vui lòng kiểm tra và thực hiện các biện pháp bảo quản phù hợp.",
                humidity,
                weatherCondition
        );
        return createNotification(WEATHER_ALERT_TITLE, content, NotificationType.CRITICAL);
    }

    @Transactional
    public Optional<Notification> createWithDigest(
            String title,
            String content,
            NotificationType type,
            String targetRole,
            String digestKey,
            DigestMode mode,
            String sourceType,
            Long sourceId
    ) {
        if (mode == DigestMode.NONE || digestKey == null || digestKey.isBlank()) {
            return Optional.of(createNotification(title, content, type, targetRole, digestKey, sourceType, sourceId));
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime since = mode == DigestMode.WEEKLY ? now.minusDays(7) : now.minusDays(1);
        if (notificationRepository.existsByDigestKeyAndCreatedAtAfter(digestKey, since)) {
            return Optional.empty();
        }

        return Optional.of(createNotification(title, content, type, targetRole, digestKey, sourceType, sourceId));
    }

    @Transactional
    public void createExportShortageAlert(
            String exportCode,
            Long productId,
            String productName,
            long required,
            long available
    ) {
        String safeName = productName == null ? ("Sản phẩm #" + productId) : productName;
        String title = "Thiếu hàng khi xuất kho";
        String content = String.format(
                "Đơn %s thiếu tồn: %s (cần %d, khả dụng %d). Vui lòng kiểm tra tồn kho và reservation.",
                exportCode == null ? "-" : exportCode,
                safeName,
                required,
                available
        );
        String digestKey = "EXPORT_SHORTAGE:" + (exportCode == null ? "UNKNOWN" : exportCode) + ":" + productId;
        createWithDigest(
                title,
                content,
                NotificationType.CRITICAL,
                ROLE_MANAGER,
                digestKey,
                DigestMode.DAILY,
                "EXPORT_ORDER",
                null
        );
    }

    @Transactional
    public void createJobFailureAlert(String area, String detailMessage, String targetRole, String sourceType, Long sourceId) {
        String title = "Job thất bại: " + (area == null ? "Hệ thống" : area);
        String content = detailMessage == null || detailMessage.isBlank()
                ? "Có lỗi xảy ra trong quá trình xử lý. Vui lòng kiểm tra lại."
                : detailMessage;
        String digestKey = "JOB_FAIL:" + (area == null ? "SYSTEM" : area.toUpperCase(Locale.ROOT));
        createWithDigest(
                title,
                content,
                NotificationType.SYSTEM,
                targetRole,
                digestKey,
                DigestMode.DAILY,
                sourceType,
                sourceId
        );
    }

    @Transactional
    public void ensureAuditWarningDigest() {
        long warningCount = auditLogRepository.countActiveWarnings();
        if (warningCount <= 0) {
            return;
        }
        String title = "Audit cảnh báo chưa xử lý";
        String content = "Hiện có " + warningCount + " bản ghi audit có cảnh báo (warning=) chưa được bỏ qua.";
        createWithDigest(
                title,
                content,
                NotificationType.MANAGEMENT,
                ROLE_MANAGER,
                "AUDIT_WARNING_DAILY",
                DigestMode.DAILY,
                "AUDIT_LOG",
                null
        );
        if (LocalDate.now().getDayOfWeek() == DayOfWeek.MONDAY) {
            createWithDigest(
                    "Tổng hợp cảnh báo audit (tuần)",
                    content,
                    NotificationType.MANAGEMENT,
                    ROLE_MANAGER,
                    "AUDIT_WARNING_WEEKLY",
                    DigestMode.WEEKLY,
                    "AUDIT_LOG",
                    null
            );
        }
    }

    @Transactional
    public boolean markRead(Long notificationId) {
        if (notificationId == null) {
            return false;
        }
        Optional<Notification> opt = notificationRepository.findById(notificationId);
        if (opt.isEmpty()) {
            return false;
        }
        Notification notification = opt.get();
        if (!STATUS_READ.equalsIgnoreCase(notification.getStatus())
                && !STATUS_PROCESSED.equalsIgnoreCase(notification.getStatus())) {
            notification.setStatus(STATUS_READ);
            notification.setReadBy(getCurrentUserId().orElse(null));
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
        return true;
    }

    @Transactional
    public boolean markProcessed(Long notificationId) {
        if (notificationId == null) {
            return false;
        }
        Optional<Notification> opt = notificationRepository.findById(notificationId);
        if (opt.isEmpty()) {
            return false;
        }
        Notification notification = opt.get();
        if (!STATUS_PROCESSED.equalsIgnoreCase(notification.getStatus())) {
            notification.setStatus(STATUS_PROCESSED);
            notification.setProcessedBy(getCurrentUserId().orElse(null));
            notification.setProcessedAt(LocalDateTime.now());
            if (!STATUS_READ.equalsIgnoreCase(notification.getStatus())) {
                notification.setReadBy(notification.getProcessedBy());
                notification.setReadAt(LocalDateTime.now());
            }
            notificationRepository.save(notification);
        }
        return true;
    }

    public Optional<Long> getCurrentUserId() {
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

    public boolean hasRecentWeatherAlert(LocalDateTime since) {
        return notificationRepository.existsByTypeAndTitleAndCreatedAtAfter(
                NotificationType.CRITICAL,
                WEATHER_ALERT_TITLE,
                since
        );
    }

    private boolean isLegacyAssignmentNotification(Notification notification) {
        String normalized = normalizeForMatch(notification.getTitle())
                + " "
                + normalizeForMatch(notification.getContent());
        return normalized.contains("phan viec")
                || normalized.contains("giao viec")
                || normalized.contains("task assignment")
                || normalized.contains("assignment");
    }

    private boolean matchesKeyword(NotificationView view, String keyword) {
        if (keyword == null) {
            return true;
        }
        String lower = keyword.toLowerCase();
        Notification n = view.getNotification();
        return containsIgnoreCase(n.getTitle(), lower)
                || containsIgnoreCase(n.getContent(), lower);
    }

    private boolean containsIgnoreCase(String input, String keywordLower) {
        return input != null && input.toLowerCase().contains(keywordLower);
    }

    private List<String> resolveRoleFilters() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return List.of("ALL");
        }
        Set<String> roles = authentication.getAuthorities().stream()
                .map(authority -> normalizeRole(authority.getAuthority()))
                .filter(role -> !role.isBlank())
                .collect(Collectors.toSet());
        if (roles.contains(ROLE_ADMIN)) {
            return List.of(ROLE_ADMIN, ROLE_MANAGER, ROLE_STAFF, "ALL");
        }
        if (roles.isEmpty()) {
            return List.of("ALL");
        }
        return roles.stream().toList();
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return "";
        }
        String trimmed = role.trim();
        if (trimmed.startsWith("ROLE_")) {
            return trimmed.substring(5);
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }

    private String normalizeForMatch(String value) {
        if (value == null) {
            return "";
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{M}", "").toLowerCase();
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}
