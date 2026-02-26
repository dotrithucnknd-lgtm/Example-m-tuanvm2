package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.NotificationView;
import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationAssignment;
import com.cereal_management.model.NotificationType;
import com.cereal_management.model.Role;
import com.cereal_management.model.User;
import com.cereal_management.model.UserRole;
import com.cereal_management.repository.NotificationAssignmentRepository;
import com.cereal_management.repository.NotificationRepository;
import com.cereal_management.repository.RoleRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.UserRoleRepository;

@Service
public class NotificationService {

    private static final String WEATHER_ALERT_TITLE = "Cảnh báo thời tiết";
    private static final String TASK_STATUS_OPEN = "OPEN";

    private final NotificationRepository notificationRepository;
    private final NotificationAssignmentRepository notificationAssignmentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationAssignmentRepository notificationAssignmentRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.notificationAssignmentRepository = notificationAssignmentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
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
            String keyword,
            Boolean onlyAssignments,
            Long currentUserId
    ) {
        List<Notification> all = notificationRepository.filter(fromDate, toDate, type);
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> notificationIds = all.stream()
                .map(Notification::getId)
                .toList();
        List<NotificationAssignment> assignments = notificationAssignmentRepository.findByNotificationIdIn(notificationIds);
        Map<Long, NotificationAssignment> assignmentByNotificationId = assignments.stream()
                .collect(Collectors.toMap(NotificationAssignment::getNotificationId, a -> a, (a, b) -> a));

        Map<Long, String> usernameById = loadUsernames(assignments);
        String normalizedKeyword = normalize(keyword);
        boolean assignmentOnly = Boolean.TRUE.equals(onlyAssignments);

        return all.stream()
                .map(notification -> {
                    NotificationAssignment assignment = assignmentByNotificationId.get(notification.getId());
                    String senderName = assignment == null ? null : usernameById.get(assignment.getSenderUserId());
                    String receiverName = assignment == null ? null : usernameById.get(assignment.getReceiverUserId());
                    return new NotificationView(notification, assignment, senderName, receiverName);
                })
                .filter(view -> isVisibleToUser(view, currentUserId))
                .filter(view -> !assignmentOnly || view.isAssignment())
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

    @Transactional
    public NotificationAssignment createAssignmentNotification(
            Long senderUserId,
            Long receiverUserId,
            String title,
            String content,
            LocalDate dueDate
    ) {
        Notification notification = createNotification(title, content, NotificationType.MANAGEMENT);
        NotificationAssignment assignment = new NotificationAssignment(
                notification.getId(),
                senderUserId,
                receiverUserId,
                dueDate
        );
        assignment.setTaskStatus(TASK_STATUS_OPEN);
        return notificationAssignmentRepository.save(assignment);
    }

    public List<User> getAssignableUsers(Long currentUserId) {
        Set<String> roleCodes = getRoleCodesForUser(currentUserId);

        if (roleCodes.contains("ADMIN")) {
            Set<Long> excluded = userIdsByRoleCode("ADMIN");
            return userRepository.findAll().stream()
                    .filter(u -> u.getUserId() != null && !excluded.contains(u.getUserId()))
                    .toList();
        }

        if (roleCodes.contains("WAREHOUSE_MANAGER")) {
            Set<Long> staff = userIdsByRoleCode("WAREHOUSE_STAFF");
            Set<Long> partner = userIdsByRoleCode("PARTNER");
            Set<Long> targetIds = new HashSet<>();
            targetIds.addAll(staff);
            targetIds.addAll(partner);
            if (targetIds.isEmpty()) {
                return Collections.emptyList();
            }
            return userRepository.findAllById(targetIds).stream()
                    .sorted(Comparator.comparing(User::getUsername, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }

        return Collections.emptyList();
    }

    public boolean canAssignTask(Long currentUserId) {
        Set<String> roleCodes = getRoleCodesForUser(currentUserId);
        return roleCodes.contains("ADMIN") || roleCodes.contains("WAREHOUSE_MANAGER");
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

    private boolean isVisibleToUser(NotificationView view, Long currentUserId) {
        NotificationAssignment assignment = view.getAssignment();
        if (assignment == null) {
            return true;
        }
        if (currentUserId == null) {
            return false;
        }
        return currentUserId.equals(assignment.getReceiverUserId())
                || currentUserId.equals(assignment.getSenderUserId());
    }

    private boolean matchesKeyword(NotificationView view, String keyword) {
        if (keyword == null) {
            return true;
        }
        String lower = keyword.toLowerCase();
        Notification n = view.getNotification();
        return containsIgnoreCase(n.getTitle(), lower)
                || containsIgnoreCase(n.getContent(), lower)
                || containsIgnoreCase(view.getSenderName(), lower)
                || containsIgnoreCase(view.getReceiverName(), lower);
    }

    private boolean containsIgnoreCase(String input, String keywordLower) {
        return input != null && input.toLowerCase().contains(keywordLower);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Map<Long, String> loadUsernames(Collection<NotificationAssignment> assignments) {
        Set<Long> userIds = new HashSet<>();
        for (NotificationAssignment assignment : assignments) {
            userIds.add(assignment.getSenderUserId());
            userIds.add(assignment.getReceiverUserId());
        }
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> usernames = new HashMap<>();
        for (User user : userRepository.findAllById(userIds)) {
            usernames.put(user.getUserId(), user.getUsername());
        }
        return usernames;
    }

    private Set<String> getRoleCodesForUser(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<UserRole> userRoles = userRoleRepository.findByUserId(userId);
        if (userRoles.isEmpty()) {
            return Collections.emptySet();
        }
        Set<Long> roleIds = userRoles.stream().map(UserRole::getRoleId).collect(Collectors.toSet());
        return roleRepository.findAllById(roleIds).stream()
                .map(Role::getRoleCode)
                .collect(Collectors.toSet());
    }

    private Set<Long> userIdsByRoleCode(String roleCode) {
        Optional<Role> role = roleRepository.findByRoleCode(roleCode);
        if (role.isEmpty()) {
            return Collections.emptySet();
        }
        return userRoleRepository.findByRoleId(role.get().getRoleId()).stream()
                .map(UserRole::getUserId)
                .collect(Collectors.toSet());
    }
}
