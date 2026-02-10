package com.cereal_management.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@Controller
public class SettingsController {
    @GetMapping("/settings")
    public String getSettingsPage() {
        return "setting-list";
    }
}
