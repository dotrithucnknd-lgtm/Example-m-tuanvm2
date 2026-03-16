package com.cereal_management.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.Role;
import com.cereal_management.model.User;
import com.cereal_management.model.UserRole;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.RoleRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.UserRoleRepository;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class UserManagementController {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final PartnerRepository partnerRepository;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public UserManagementController(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            PartnerRepository partnerRepository
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.partnerRepository = partnerRepository;
    }

    @GetMapping("/users")
    public String userList(Model model) {
        List<User> users = userRepository.findAll();
        List<UserRole> userRoles = userRoleRepository.findAll();
        List<Role> roles = roleRepository.findAll();

        Map<Long, Role> roleById = roles.stream()
                .collect(Collectors.toMap(Role::getRoleId, Function.identity(), (a, b) -> a));

        Map<Long, List<UserRole>> rolesByUserId = userRoles.stream()
                .collect(Collectors.groupingBy(UserRole::getUserId));

        List<UserView> views = users.stream()
                .map(user -> toView(user, rolesByUserId.get(user.getUserId()), roleById))
                .collect(Collectors.toList());

        model.addAttribute("users", views);
        return "user-list";
    }

    @GetMapping("/users/create")
    public String createUserPage(Model model) {
        model.addAttribute("isCreate", true);
        String today = LocalDateTime.now().format(DATE_FORMAT);
        model.addAttribute("userForm", new UserView(null, "", "", "", "WAREHOUSE_STAFF", "ACTIVE", today, null));
        model.addAttribute("partners", partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE"));
        return "user-detail";
    }

    @GetMapping("/users/{id}")
    public String editUserPage(@PathVariable Long id, Model model) {
        Optional<User> user = userRepository.findByUserId(id);
        if (user.isEmpty()) {
            model.addAttribute("errorMessage", "User not found.");
            model.addAttribute("isCreate", false);
            model.addAttribute("userForm", new UserView(id, "", "", "", "WAREHOUSE_STAFF", "ACTIVE", "", null));
            model.addAttribute("partners", partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE"));
            return "user-detail";
        }

        if ("INACTIVE".equalsIgnoreCase(user.get().getStatus())) {
            model.addAttribute("errorMessage", "Inactive users cannot be edited.");
            return "redirect:/users";
        }

        List<UserRole> userRoles = userRoleRepository.findByUserId(id);
        List<Role> roles = roleRepository.findAll();
        Map<Long, Role> roleById = roles.stream()
                .collect(Collectors.toMap(Role::getRoleId, Function.identity(), (a, b) -> a));

        UserView view = toView(user.get(), userRoles, roleById);
        model.addAttribute("isCreate", false);
        model.addAttribute("userForm", view);
        model.addAttribute("partners", partnerRepository.findByStatusIgnoreCaseOrderByPartnerNameAsc("ACTIVE"));
        return "user-detail";
    }

    @PostMapping("/users/create")
    public String createUser(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam(required = false) String fullName,
            @RequestParam String role,
            @RequestParam String status,
            @RequestParam(required = false) String createdAt,
            @RequestParam(required = false) Long partnerId,
            @RequestParam String password,
            RedirectAttributes redirectAttributes
    ) {
        if (userRepository.findByUsername(username).isPresent()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Username already exists.");
            return "redirect:/users/create";
        }
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Email already exists.");
            return "redirect:/users/create";
        }

        User user = new User(username, passwordEncoder.encode(password), email);
        user.setFullName(fullName);
        user.setStatus(status);
        user.setCreatedAt(parseCreatedAt(createdAt));
        if ("PARTNER".equalsIgnoreCase(role)) {
            if (partnerId == null || partnerRepository.findById(partnerId).isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Please select a valid partner for partner account.");
                return "redirect:/users/create";
            }
            user.setPartnerId(partnerId);
        } else {
            user.setPartnerId(null);
        }
        userRepository.save(user);

        assignRole(user.getUserId(), role);

        redirectAttributes.addFlashAttribute("successMessage", "User created: " + username);
        return "redirect:/users";
    }

    @PostMapping("/users/{id}")
    public String updateUser(
            @PathVariable Long id,
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam(required = false) String fullName,
            @RequestParam String role,
            @RequestParam String status,
            @RequestParam(required = false) String createdAt,
            @RequestParam(required = false) Long partnerId,
            RedirectAttributes redirectAttributes
    ) {
        Optional<User> userOpt = userRepository.findByUserId(id);
        if (userOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "User not found.");
            return "redirect:/users";
        }

        User user = userOpt.get();
        if ("INACTIVE".equalsIgnoreCase(user.getStatus())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Inactive users cannot be edited.");
            return "redirect:/users";
        }
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setStatus(status);
        user.setCreatedAt(parseCreatedAt(createdAt));
        if ("PARTNER".equalsIgnoreCase(role)) {
            if (partnerId == null || partnerRepository.findById(partnerId).isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Please select a valid partner for partner account.");
                return "redirect:/users/" + id;
            }
            user.setPartnerId(partnerId);
        } else {
            user.setPartnerId(null);
        }
        userRepository.save(user);

        assignRole(id, role);

        redirectAttributes.addFlashAttribute("successMessage", "User updated: #" + id);
        return "redirect:/users";
    }

    @PostMapping("/users/{id}/password")
    public String resetPassword(
            @PathVariable Long id,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            RedirectAttributes redirectAttributes
    ) {
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Password confirmation does not match.");
            return "redirect:/users/" + id;
        }
        Optional<User> userOpt = userRepository.findByUserId(id);
        if (userOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "User not found.");
            return "redirect:/users";
        }
        User user = userOpt.get();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "Password reset for user #" + id);
        return "redirect:/users/" + id;
    }

    private void assignRole(Long userId, String roleCode) {
        if (userId == null || roleCode == null || roleCode.isBlank()) {
            return;
        }

        List<UserRole> existing = userRoleRepository.findByUserId(userId);
        if (!existing.isEmpty()) {
            userRoleRepository.deleteAll(existing);
        }

        Optional<Role> role = roleRepository.findByRoleCode(roleCode);
        if (role.isEmpty()) {
            return;
        }
        UserRole userRole = new UserRole(userId, role.get().getRoleId());
        userRoleRepository.save(userRole);
    }

    private UserView toView(User user, List<UserRole> userRoles, Map<Long, Role> roleById) {
        String roleCode = "WAREHOUSE_STAFF";
        if (userRoles != null && !userRoles.isEmpty()) {
            UserRole firstRole = userRoles.get(0);
            Role role = roleById.get(firstRole.getRoleId());
            if (role != null && role.getRoleCode() != null) {
                roleCode = role.getRoleCode().replace("ROLE_", "");
            }
        }

        String createdAt = user.getCreatedAt() == null ? "" : user.getCreatedAt().format(DATE_FORMAT);
        String status = user.getStatus() == null ? "ACTIVE" : user.getStatus();
        String fullName = user.getFullName() == null ? "" : user.getFullName();

        return new UserView(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                fullName,
                roleCode,
                status,
                createdAt,
                user.getPartnerId()
        );
    }

    private LocalDateTime parseCreatedAt(String createdAt) {
        if (createdAt == null || createdAt.isBlank()) {
            return LocalDateTime.now();
        }
        return LocalDate.parse(createdAt, DATE_FORMAT).atStartOfDay();
    }

    public static class UserView {
        private final Long id;
        private final String username;
        private final String email;
        private final String fullName;
        private final String role;
        private final String status;
        private final String createdAt;
        private final Long partnerId;

        public UserView(Long id, String username, String email, String fullName, String role, String status, String createdAt, Long partnerId) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.fullName = fullName;
            this.role = role;
            this.status = status;
            this.createdAt = createdAt;
            this.partnerId = partnerId;
        }

        public Long getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getEmail() {
            return email;
        }

        public String getFullName() {
            return fullName;
        }

        public String getRole() {
            return role;
        }

        public String getStatus() {
            return status;
        }

        public String getCreatedAt() {
            return createdAt;
        }

        public Long getPartnerId() {
            return partnerId;
        }
    }
}
