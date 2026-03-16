package com.cereal_management.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.NotificationView;
import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.model.User;
import com.cereal_management.repository.NotificationRepository;
import com.cereal_management.repository.UserRepository;

@Service
public class NotificationService {

    private static final String WEATHER_ALERT_TITLE = "Cảnh báo thời tiết";
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    public List<Notification> getNotifications(
            LocalDate fromDate,
            LocalDate toDate,
            NotificationType type
    ) {
        return notificationRepository.filter(fromDate, toDate, type);
    }

    public List<NotificationView> getNotificationViews(
            LocalDate fromDate,
            LocalDate toDate,
            NotificationType type,
            String keyword
    ) {
        List<Notification> all = notificationRepository.filter(fromDate, toDate, type);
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
