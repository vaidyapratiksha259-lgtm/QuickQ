package com.example.quickq.controller;

import com.example.quickq.model.User;
import com.example.quickq.service.UserService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public String register(
            @ModelAttribute User user,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model) {

        if (!user.getPassword().equals(confirmPassword)) {
            model.addAttribute("error",
                    "Password and Confirm Password do not match.");
            return "register";
        }

        if (userService.emailExists(user.getEmail())) {
            model.addAttribute("error",
                    "This email is already registered.");
            return "register";
        }

        if (userService.phoneExists(user.getPhone())) {
            model.addAttribute("error",
                    "This mobile number is already registered.");
            return "register";
        }

        userService.registerCustomer(user);

        return "redirect:/login?registered";
    }
}