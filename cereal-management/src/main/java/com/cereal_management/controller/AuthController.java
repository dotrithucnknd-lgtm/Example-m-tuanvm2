package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cereal_management.model.User;
import com.cereal_management.service.UserService;

import jakarta.servlet.http.HttpSession;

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
            Model model
    ) {
        if (error != null) {
            model.addAttribute("error", "Ten dang nhap hoac mat khau khong dung");
        }
        if (logout != null) {
            model.addAttribute("msg", "Da dang xuat");
        }
        return "login";
    }

    @GetMapping("/forgot")
    public String forgotPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot")
    public String doForgot(@RequestParam String email, Model model) {
        User u = userService.findByEmail(email);
        if (u != null) {
            model.addAttribute("message", "Gui lien ket dat lai mat khau toi: " + email);
            model.addAttribute("resetLink", "/reset?email=" + email);
        } else {
            model.addAttribute("message", "Khong tim thay email trong he thong");
        }
        return "forgot-password";
    }

    @GetMapping("/reset")
    public String resetPage(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("email", email);
        return "reset-password";
    }

    @PostMapping("/reset")
    public String doReset(@RequestParam String email, @RequestParam String newPassword, Model model) {
        boolean ok = userService.resetPasswordByEmail(email, newPassword);
        if (ok) {
            model.addAttribute("message", "Dat lai mat khau thanh cong cho: " + email);
            return "login";
        } else {
            model.addAttribute("error", "Khong tim thay tai khoan voi email: " + email);
            return "reset-password";
        }
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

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

    @GetMapping("/change-password")
    public String changePasswordPage(HttpSession session, Model model) {
        Object o = session.getAttribute("user");
        if (o == null) {
            return "redirect:/login";
        }
        return "change-password";
    }

    @PostMapping("/change-password")
    public String doChangePassword(HttpSession session,
            @RequestParam String oldPassword,
            @RequestParam String newPassword,
            Model model) {
        Object o = session.getAttribute("user");
        if (o == null) {
            return "redirect:/login";
        }
        String username = o.toString();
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
