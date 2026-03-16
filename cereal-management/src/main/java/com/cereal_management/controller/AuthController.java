package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.util.StringUtils;

import com.cereal_management.model.User;
import com.cereal_management.service.UserService;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @GetMapping("/")
    public String index(Model model, Authentication authentication) {
        model.addAttribute("title", "Trang chủ - Quản lý kho xuất nhập khẩu");
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
        }
        return "home";
    }

    @GetMapping("/home")
    public String home(Model model, Authentication authentication) {
        model.addAttribute("title", "Trang chủ - Quản lý kho xuất nhập khẩu");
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
            model.addAttribute("error", "Tên đăng nhập đã tồn tại");
            return "register";
        }
        boolean ok = userService.register(username, password, email);
        if (ok) {
            model.addAttribute("message", "Đăng ký thành công. Vui lòng đăng nhập.");
            return "login";
        } else {
            model.addAttribute("error", "Đăng ký thất bại. Kiểm tra dữ liệu.");
            return "register";
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    @GetMapping("/profile")
    public String profile(Model model, Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            model.addAttribute("error", "Bạn chưa đăng nhập");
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
    @GetMapping("/change-password")
    public String changePasswordPage(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        if (user != null) {
            model.addAttribute("user", user);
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
            model.addAttribute("message", "Đổi mật khẩu thành công");
            User u = userService.findByUsername(username);
            model.addAttribute("user", u);
            return "profile";
        } else {
            model.addAttribute("error", "Mật khẩu cũ không đúng");
            User u = userService.findByUsername(username);
            model.addAttribute("user", u);
            return "change-password";
        }
    }

    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    @PostMapping("/profile/avatar")
    public String uploadAvatar(
            Authentication authentication,
            @RequestParam("avatar") MultipartFile avatar,
            RedirectAttributes redirectAttributes
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        if (avatar == null || avatar.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng chọn ảnh đại diện.");
            return "redirect:/profile";
        }

        String contentType = avatar.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            redirectAttributes.addFlashAttribute("error", "Định dạng ảnh không hợp lệ.");
            return "redirect:/profile";
        }

        if (avatar.getSize() > 10 * 1024 * 1024) {
            redirectAttributes.addFlashAttribute("error", "Ảnh quá lớn (tối đa 10MB).");
            return "redirect:/profile";
        }

        String username = authentication.getName();
        User user = userService.findByUsername(username);
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy người dùng.");
            return "redirect:/profile";
        }

        String extension = StringUtils.getFilenameExtension(avatar.getOriginalFilename());
        if (extension == null || extension.isBlank()) {
            if (contentType.contains("png")) {
                extension = "png";
            } else if (contentType.contains("webp")) {
                extension = "webp";
            } else {
                extension = "jpg";
            }
        }
        extension = extension.toLowerCase();
        if (!extension.equals("png") && !extension.equals("jpg") && !extension.equals("jpeg")
                && !extension.equals("webp")) {
            redirectAttributes.addFlashAttribute("error", "Định dạng ảnh không được hỗ trợ.");
            return "redirect:/profile";
        }

        String fileName = String.format("user-%d-%d.%s", user.getUserId(), System.currentTimeMillis(), extension);
        Path uploadDir = Path.of("uploads", "avatars");

        try {
            Files.createDirectories(uploadDir);
            Path destination = uploadDir.resolve(fileName);
            Files.copy(avatar.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            redirectAttributes.addFlashAttribute("error", "Không thể lưu ảnh: " + ex.getMessage());
            return "redirect:/profile";
        }

        user.setAvatarUrl("/uploads/avatars/" + fileName);
        userService.save(user);
        redirectAttributes.addFlashAttribute("message", "Cập nhật ảnh đại diện thành công.");
        return "redirect:/profile";
    }

}
