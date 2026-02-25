package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cereal_management.model.User;
import com.cereal_management.service.UserService;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @GetMapping("/")
    public String index(Model model, Authentication authentication) {
        model.addAttribute("title", "Trang Chu - Quan Ly Kho Xuat Nhap Khau");
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
        }
        return "home";
    }

    @GetMapping("/home")
    public String home(Model model, Authentication authentication) {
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
            model.addAttribute("error", "Khong tim thay thong tin nguoi dung");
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
            model.addAttribute("message", "Doi mat khau thanh cong");
            User u = userService.findByUsername(username);
            model.addAttribute("user", u);
            return "profile";
        } else {
            model.addAttribute("error", "Mat khau cu khong dung");
            return "change-password";
        }
    }
}
