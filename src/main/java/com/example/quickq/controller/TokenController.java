package com.example.quickq.controller;

import com.example.quickq.model.BankService;
import com.example.quickq.model.QueueToken;
import com.example.quickq.model.User;
import com.example.quickq.repository.BankServiceRepository;
import com.example.quickq.service.EmailService;
import com.example.quickq.service.QueueService;
import com.example.quickq.service.UserService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TokenController {

    private final QueueService queueService;
    private final UserService userService;
    private final BankServiceRepository bankServiceRepository;
    private final EmailService emailService;

    public TokenController(
            QueueService queueService,
            UserService userService,
            BankServiceRepository bankServiceRepository,
            EmailService emailService) {

        this.queueService = queueService;
        this.userService = userService;
        this.bankServiceRepository = bankServiceRepository;
        this.emailService = emailService;
    }

    @PostMapping("/customer/book-token")
    public String bookToken(
            @RequestParam("serviceId") Long serviceId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User customer = userService.getUserByEmail(
                authentication.getName()
        );

        BankService bankService = bankServiceRepository
                .findById(serviceId)
                .orElse(null);

        if (bankService == null || !bankService.isActive()) {
            redirectAttributes.addFlashAttribute(
                    "error", "Selected service is not available."
            );
            return "redirect:/customer/book-token";
        }

        if (bankService.getAverageServiceTime() == null
                || bankService.getAverageServiceTime() <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error", "Service time is not configured."
            );
            return "redirect:/customer/book-token";
        }

        QueueToken token = queueService.bookToken(
                customer,
                bankService
        );

        try {
            emailService.sendEmail(
                    customer.getEmail(),
                    "QuickQ Token Booking Confirmation",
                    "Hello " + customer.getName()
                            + ",\n\nYour token has been booked successfully."
                            + "\nToken Number: " + token.getTokenNumber()
                            + "\nService: " + bankService.getServiceName()
                            + "\nEstimated Waiting Time: "
                            + token.getWaitingTime() + " minutes."
                            + "\n\nThank you for using QuickQ."
            );
        } catch (Exception e) {
            System.err.println(
                    "Booking email could not be sent: " + e.getMessage()
            );
        }

        redirectAttributes.addFlashAttribute(
                "success", "Your token has been booked successfully."
        );

        return "redirect:/customer/my-token";
    }
}