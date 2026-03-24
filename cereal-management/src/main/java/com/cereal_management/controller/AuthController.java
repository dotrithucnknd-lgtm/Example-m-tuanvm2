package com.cereal_management.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.User;
import com.cereal_management.service.UserService;

@Controller
public class AuthController {

    private static final Set<String> ALLOWED_AVATAR_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_AVATAR_SIZE = 10L * 1024 * 1024;
    private static final String AVATAR_UPLOAD_DIR = "uploads/avatars";

    @Autowired
    private UserService userService;

    @GetMapping("/")
    public String index(Model model, Authentication authentication) {
        String redirectPath = resolveHomeRedirect(authentication);
        if (redirectPath != null) {
            return "redirect:" + redirectPath;
        }
        model.addAttribute("title", "Trang Chu - Quan Ly Kho Xuat Nhap Khau");
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
        }
        return "home";
    }

    @GetMapping("/home")
    public String home(Model model, Authentication authentication) {
        String redirectPath = resolveHomeRedirect(authentication);
        if (redirectPath != null) {
            return "redirect:" + redirectPath;
        }
        model.addAttribute("title", "Trang Chu - Quan Ly Kho Xuat Nhap Khau");
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
        }
        return "home";
    }

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            @RequestParam(required = false) String recover,
            Model model
    ) {
        if (error != null) {
            model.addAttribute("error", "Email Gmail hoặc mật khẩu không đúng");
        }
        if (logout != null) {
            model.addAttribute("msg", "Đã đăng xuất");
        }
        if (recover != null) {
            model.addAttribute("msg", "Vui lòng liên hệ quản trị viên qua Gmail để phục hồi mật khẩu.");
        }
        return "login";
    }

    @GetMapping("/forgot")
    public String forgotPage() {
        return "redirect:/login?recover=true";
    }

    @PostMapping("/forgot")
    public String doForgot(@RequestParam String email, Model model) {
        return "redirect:/login?recover=true";
    }

    @GetMapping("/reset")
    public String resetPage(@RequestParam(required = false) String email, Model model) {
        return "redirect:/login?recover=true";
    }

    @PostMapping("/reset")
    public String doReset(@RequestParam String email, @RequestParam String newPassword, Model model) {
        return "redirect:/login?recover=true";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/register")
    public String doRegister(@RequestParam String username, @RequestParam String password, @RequestParam String email,
            Model model) {
        if (userService.findByUsername(username) != null) {
            model.addAttribute("error", "Ten dang nhap da ton tai");
            return "register";
        }
        boolean ok = userService.register(username, password, email);
        if (ok) {
            model.addAttribute("message", "Dang ky thanh cong. Vui long dang nhap.");
            return "login";
        } else {
            model.addAttribute("error", "Dang ky that bai. Kiem tra du lieu.");
            return "register";
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    @GetMapping("/profile")
    public String profile(Model model, Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            model.addAttribute("error", "Ban chua dang nhap");
            return "login";
        }

        String username = authentication.getName();
        User user = userService.findByUsername(username);

        if (user == null) {
            model.addAttribute("error", "Không tìm thấy thông tin người dùng");
            return "login";
        }

        model.addAttribute("user", user);
        return "profile";
    }

    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    @PostMapping("/profile/avatar")
    public String updateAvatar(
            Authentication authentication,
            @RequestParam("avatar") MultipartFile avatar,
            RedirectAttributes redirectAttributes
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(authentication.getName());
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy thông tin người dùng.");
            return "redirect:/profile";
        }

        if (avatar == null || avatar.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng chọn ảnh trước khi cập nhật.");
            return "redirect:/profile";
        }

        if (!ALLOWED_AVATAR_TYPES.contains(avatar.getContentType())) {
            redirectAttributes.addFlashAttribute("error", "Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP.");
            return "redirect:/profile";
        }

        if (avatar.getSize() > MAX_AVATAR_SIZE) {
            redirectAttributes.addFlashAttribute("error", "Ảnh vượt quá giới hạn 10MB.");
            return "redirect:/profile";
        }

        try {
            String avatarUrl = saveAvatarFile(avatar, user.getUsername());
            user.setAvatarUrl(avatarUrl);
            userService.save(user);
            redirectAttributes.addFlashAttribute("message", "Cập nhật ảnh đại diện thành công.");
        } catch (IOException ex) {
            redirectAttributes.addFlashAttribute("error", "Không thể lưu ảnh đại diện. Vui lòng thử lại.");
        }

        return "redirect:/profile";
    }

    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    @GetMapping("/change-password")
    public String changePasswordPage(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        return "change-password";
    }

    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    @PostMapping("/change-password")
    public String doChangePassword(Authentication authentication,
            @RequestParam String oldPassword,
            @RequestParam String newPassword,
            Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        boolean ok = userService.changePassword(username, oldPassword, newPassword);
        if (ok) {
            model.addAttribute("message", "Đổi mật khẩu thành công.");
            User u = userService.findByUsername(username);
            model.addAttribute("user", u);
            return "profile";
        } else {
            model.addAttribute("error", "Mật khẩu cũ không đúng.");
            return "change-password";
        }
    }

    private String saveAvatarFile(MultipartFile file, String username) throws IOException {
        Path uploadPath = Paths.get(AVATAR_UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String originalFilename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex >= 0) {
            extension = originalFilename.substring(dotIndex);
        }

        String safeUsername = (username == null || username.isBlank()) ? "user" : username.replaceAll("[^a-zA-Z0-9_-]", "_");
        String fileName = safeUsername + "_" + UUID.randomUUID() + extension;
        Path targetPath = uploadPath.resolve(fileName);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/avatars/" + fileName;
    }

    private String resolveHomeRedirect(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        if (hasRole(authentication, "ROLE_WAREHOUSE_MANAGER")
                || hasRole(authentication, "ROLE_WAREHOUSE_STAFF")) {
            return "/dashboard";
        }
        return null;
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equalsIgnoreCase(authority.getAuthority()));
    }
}
