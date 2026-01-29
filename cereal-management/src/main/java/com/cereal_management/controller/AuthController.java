package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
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

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error, Model model) {
        model.addAttribute("error", error);
        return "login";
    }

    @PostMapping("/login")
public String doLogin(@RequestParam String username, @RequestParam String password, HttpSession session, Model model) {
    if (userService.authenticate(username, password)) {
        session.setAttribute("user", username);
        // session timeout 10 minutes (seconds)
        session.setMaxInactiveInterval(60 * 10);
        return "redirect:/dashboard";
    } else {
        model.addAttribute("error", "Tên đăng nhập hoặc mật khẩu không đúng");
        return "login";
    }
}

    @GetMapping("/forgot")
    public String forgotPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot")
    public String doForgot(@RequestParam String email, Model model) {
        User u = userService.findByEmail(email);
        if (u != null) {
            // In a real app: send reset email. Here we just show a message.
            model.addAttribute("message", "Gửi liên kết đặt lại mật khẩu tới: " + email);
            // For demo: provide direct reset link to a reset page
            model.addAttribute("resetLink", "/reset?email=" + email);
        } else {
            model.addAttribute("message", "Không tìm thấy email trong hệ thống");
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
            model.addAttribute("message", "Đặt lại mật khẩu thành công cho: " + email);
            return "login";
        } else {
            model.addAttribute("error", "Không tìm thấy tài khoản với email: " + email);
            return "reset-password";
        }
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String doRegister(@RequestParam String username, @RequestParam String password, @RequestParam String email, Model model) {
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

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        Object o = session.getAttribute("user");
        if (o == null) {
            return "redirect:/login";
        }
        String username = o.toString();
        System.out.println("SESSION user = [" + o + "]");
        User u = userService.findByUsername(username);
        model.addAttribute("user", u);
        return "profile";
    }

    @GetMapping("/change-password")
    public String changePasswordPage(HttpSession session, Model model) {
        Object o = session.getAttribute("user");
        if (o == null) return "redirect:/login";
        return "change-password";
    }

    @PostMapping("/change-password")
    public String doChangePassword(HttpSession session,
            @RequestParam String oldPassword,
            @RequestParam String newPassword,
            Model model) {
        Object o = session.getAttribute("user");
        if (o == null) return "redirect:/login";
        String username = o.toString();
        System.out.println("userNOW = [" + username + "]");
        boolean ok = userService.changePassword(username, oldPassword, newPassword);
        System.out.println("CHANGE PASSWORD RESULT: " + ok);
        if (ok) {
            model.addAttribute("message", "Đổi mật khẩu thành công");
            User u = userService.findByUsername(username);
            model.addAttribute("user", u);
            return "profile";
        } else {
            model.addAttribute("error", "Mật khẩu cũ không đúng");
            return "change-password";
        }
    }
}
