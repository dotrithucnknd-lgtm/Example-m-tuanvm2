package com.cereal_management.controller;

import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/")
public class HomeController {

    @GetMapping("about")
    public String about(Model model) {
        model.addAttribute("title", "Về Chúng Tôi");
        return "about";
    }

    @GetMapping("help")
    public String help(Model model) {
        model.addAttribute("title", "Trợ Giúp và Hỗ Trợ");
        return "help";
    }

    @GetMapping("403")
    public String accessDenied() {
        return "redirect:/home";
    }

    @GetMapping("debug-login")
    @ResponseBody
    public String debugLogin(HttpSession session) {
        session.setAttribute("user", "MinhHT");
        return "Logged in as MinhHT";
    }
}
