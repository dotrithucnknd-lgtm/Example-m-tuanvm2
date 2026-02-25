package com.cereal_management.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/")
public class HomeController {

    /**
     * Hiển thị trang chủ marketing - /home
     */
    @GetMapping("home")
    public String home(Model model) {
        model.addAttribute("title", "Trang Chủ - Quản Lý Kho Xuất Nhập Khẩu");
        return "home";
    }

    /**
     * Trang dashboard sau khi đăng nhập - /dashboard
     */
    @GetMapping("dashboard")
    public String dashboard(Model model) {
        model.addAttribute("title", "Bảng Điều Khiển");
        return "dashboard";
    }

    @GetMapping("about")
    public String about(Model model) {
        model.addAttribute("title", "Ve Chung Toi");
        return "about";
    }

    @GetMapping("403")
    public String accessDenied() {
        return "403";
    }

    @GetMapping("debug-login")
    @ResponseBody
    public String debugLogin(HttpSession session) {
        session.setAttribute("user", "MinhHT");
        return "Logged in as MinhHT";
    }
}
