package com.cereal_management.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class UserManagementController {

    private static final List<UserView> DEMO_USERS = List.of(
            new UserView(1L, "admin", "admin@gmail.com", "System Admin", "ADMIN", "ACTIVE", "2026-01-15"),
            new UserView(2L, "linh", "linh@gmail.com", "Linh Tran", "WAREHOUSE_MANAGER", "ACTIVE", "2026-02-01"),
            new UserView(3L, "an", "an@gmail.com", "An Nguyen", "WAREHOUSE_STAFF", "INACTIVE", "2026-02-20")
    );

    @GetMapping("/users")
    public String userList(Model model) {
        model.addAttribute("users", DEMO_USERS);
        return "user-list";
    }

    @GetMapping("/users/create")
    public String createUserPage(Model model) {
        model.addAttribute("isCreate", true);
        model.addAttribute("userForm", new UserView(null, "", "", "", "WAREHOUSE_STAFF", "ACTIVE", ""));
        return "user-detail";
    }

    @GetMapping("/users/{id}")
    public String editUserPage(@PathVariable Long id, Model model) {
        UserView user = DEMO_USERS.stream()
                .filter(item -> item.getId().equals(id))
                .findFirst()
                .orElse(new UserView(id, "", "", "", "WAREHOUSE_STAFF", "ACTIVE", ""));
        model.addAttribute("isCreate", false);
        model.addAttribute("userForm", user);
        return "user-detail";
    }

    @PostMapping("/users/create")
    public String createUser(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam(required = false) String fullName,
            @RequestParam String role,
            @RequestParam String status,
            @RequestParam String password,
            RedirectAttributes redirectAttributes
    ) {
        redirectAttributes.addFlashAttribute("successMessage", "User created (demo mode): " + username);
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
            RedirectAttributes redirectAttributes
    ) {
        redirectAttributes.addFlashAttribute("successMessage", "User updated (demo mode): #" + id);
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
        redirectAttributes.addFlashAttribute("successMessage", "Password reset (demo mode) for user #" + id);
        return "redirect:/users/" + id;
    }

    public static class UserView {
        private final Long id;
        private final String username;
        private final String email;
        private final String fullName;
        private final String role;
        private final String status;
        private final String createdAt;

        public UserView(Long id, String username, String email, String fullName, String role, String status, String createdAt) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.fullName = fullName;
            this.role = role;
            this.status = status;
            this.createdAt = createdAt;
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
    }
}
