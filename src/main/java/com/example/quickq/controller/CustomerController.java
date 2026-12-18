package com.example.quickq.controller;

import com.example.quickq.model.User;
import com.example.quickq.model.QueueToken;
import com.example.quickq.repository.BankServiceRepository;
import com.example.quickq.service.QueueService;
import com.example.quickq.service.UserService;
import com.example.quickq.service.WaitingTimeService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class CustomerController {

    private final UserService userService;
    private final BankServiceRepository bankServiceRepository;
    private final QueueService queueService;
    private final WaitingTimeService waitingTimeService;

    public CustomerController(
            UserService userService,
            BankServiceRepository bankServiceRepository,
            QueueService queueService,
            WaitingTimeService waitingTimeService) {

        this.userService = userService;
        this.bankServiceRepository = bankServiceRepository;
        this.queueService = queueService;
        this.waitingTimeService = waitingTimeService;
    }

    @GetMapping("/customer/dashboard")
    public String customerDashboard(
            Authentication authentication,
            Model model) {

        User customer = userService.getUserByEmail(
                authentication.getName()
        );

        model.addAttribute("customer", customer);
        model.addAttribute(
                "services",
                bankServiceRepository.findByActiveTrue()
        );
        model.addAttribute(
                "tokens",
                queueService.getCustomerTokens(customer.getId())
        );

        return "customer-dashboard";
    }

    @GetMapping("/customer/book-token")
    public String bookTokenPage(
            Authentication authentication,
            Model model) {

        User customer = userService.getUserByEmail(
                authentication.getName()
        );

        model.addAttribute("customer", customer);
        model.addAttribute(
                "services",
                bankServiceRepository.findByActiveTrue()
        );

        return "book-token";
    }

    @GetMapping("/customer/my-token")
    public String myTokens(
            Authentication authentication,
            Model model) {

        User customer = userService.getUserByEmail(
                authentication.getName()
        );

        List<QueueToken> tokens =
                queueService.getCustomerTokens(customer.getId());

        Map<Long, String> riskLevels = new HashMap<>();

        for (QueueToken token : tokens) {

            if ("WAITING".equalsIgnoreCase(token.getStatus())) {

                int waitingTime = token.getWaitingTime() != null
                        ? token.getWaitingTime()
                        : 0;

                String riskLevel =
                        waitingTimeService.getWaitingLevel(waitingTime);

                riskLevels.put(token.getId(), riskLevel);
            }
        }

        model.addAttribute("customer", customer);
        model.addAttribute("tokens", tokens);
        model.addAttribute("riskLevels", riskLevels);

        return "my-token";
    }

    // CANCEL CUSTOMER'S OWN WAITING TOKEN
    @PostMapping("/customer/cancel-token")
    public String cancelToken(
            @RequestParam("tokenId") Long tokenId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User customer = userService.getUserByEmail(
                authentication.getName()
        );

        try {
            queueService.cancelWaitingToken(
                    tokenId,
                    customer.getId()
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Your token has been cancelled successfully."
            );

        } catch (IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/customer/my-token";
    }
}