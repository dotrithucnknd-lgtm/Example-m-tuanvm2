package com.cereal_management.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

	@GetMapping("/login-old")
	public String legacyLogin() {
		return "redirect:/login";
	}
}
