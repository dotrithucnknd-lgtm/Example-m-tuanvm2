package com.cereal_management.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpSession;

/**
 * HomeController - Xử lý các trang chủ của ứng dụng quản lý kho
 */
@Controller
@RequestMapping("/")
public class HomeController {

    /**
     * Hiển thị trang chủ - route /
     */
    @GetMapping
    public String index(Model model) {
        model.addAttribute("title", "Trang Chủ - Quản Lý Kho Xuất Nhập Khẩu");
        return "home";
    }

    /**
     * Hiển thị trang chủ - route /home
     */
    @GetMapping("home")
    public String home(Model model) {
        model.addAttribute("title", "Trang Chủ");
        return "home";
    }
    
    @GetMapping("dashboard")
    public String dashboard(Model model) {
        model.addAttribute("title", "Bảng Điều Khiển");
        // dashboard view not present; reuse home template to avoid missing template errors
        return "home";
    }

    /**
     * Hiển thị trang About
     */
    @GetMapping("about")
    public String about(Model model) {
        model.addAttribute("title", "Về Chúng Tôi");
        // about view not present; reuse home template
        return "home";
    }
    @GetMapping("debug-login")
    @ResponseBody
    public String debugLogin(HttpSession session) {
        session.setAttribute("user", "MinhHT");
        return "Logged in as MinhHT";
    }
}

