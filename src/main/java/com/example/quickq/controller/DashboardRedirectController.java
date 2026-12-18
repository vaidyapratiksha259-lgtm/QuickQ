package com.example.quickq.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardRedirectController {

    @GetMapping("/dashboard")
    public String redirectDashboard(Authentication authentication) {

        if (authentication == null) {
            return "redirect:/login";
        }

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_ADMIN"));

        boolean isStaff = authentication.getAuthorities()
                .stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_STAFF"));

        boolean isCustomer = authentication.getAuthorities()
                .stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_CUSTOMER"));

        if (isAdmin) {
            return "redirect:/admin/dashboard";
        }

        if (isStaff) {
            return "redirect:/staff/dashboard";
        }

        if (isCustomer) {
            return "redirect:/customer/dashboard";
        }

        return "redirect:/access-denied";
    }
}