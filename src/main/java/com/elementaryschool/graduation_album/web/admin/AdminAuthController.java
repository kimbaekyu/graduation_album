package com.elementaryschool.graduation_album.web.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminAuthController {

    @GetMapping("/admin")
    public String adminHome() {
        return "admin/index";
    }

    @GetMapping("/admin/login")
    public String loginForm(
            @RequestParam(value = "error", required = false) String error,
            Model model) {

        if (error != null) {
            model.addAttribute("error", "아이디 또는 비밀번호가 올바르지 않습니다.");
        }
        return "admin/login";
    }
}
