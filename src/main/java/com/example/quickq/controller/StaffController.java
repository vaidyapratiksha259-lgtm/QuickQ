package com.example.quickq.controller;

import com.example.quickq.model.BankService;
import com.example.quickq.model.QueueToken;
import com.example.quickq.model.User;

import com.example.quickq.repository.UserRepository;
import com.example.quickq.repository.BankServiceRepository;
import com.example.quickq.repository.QueueTokenRepository;

import com.example.quickq.service.QueueService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/staff")
public class StaffController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BankServiceRepository bankServiceRepository;

    @Autowired
    private QueueTokenRepository queueTokenRepository;

    @Autowired
    private QueueService queueService;


    // STAFF DASHBOARD
    @GetMapping("/dashboard")
    public String staffDashboard(
            Authentication authentication,
            Model model) {

        User staff = getLoggedInStaff(authentication);
        BankService bankService = getAssignedService(staff);

        QueueToken currentToken =
                queueService.getCurrentToken(bankService.getId());

        List<QueueToken> waitingQueue =
                queueService.getWaitingQueue(bankService.getId());

        model.addAttribute("staff", staff);
        model.addAttribute("bankService", bankService);
        model.addAttribute("currentToken", currentToken);
        model.addAttribute("waitingQueue", waitingQueue);

        return "staff-dashboard";
    }


    // CALL NEXT CUSTOMER
    @PostMapping("/call-next")
    public String callNextCustomer(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            User staff = getLoggedInStaff(authentication);
            BankService bankService = getAssignedService(staff);

            queueService.callNextCustomer(bankService.getId());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Next customer called successfully."
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage()
            );
        }

        return "redirect:/staff/dashboard";
    }


    // COMPLETE CURRENT TOKEN
    @PostMapping("/complete-current")
    public String completeCurrentToken(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            User staff = getLoggedInStaff(authentication);
            BankService bankService = getAssignedService(staff);

            queueService.completeCurrentToken(bankService.getId());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Customer service completed successfully."
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage()
            );
        }

        return "redirect:/staff/dashboard";
    }


    // MARK CUSTOMER ABSENT
    @PostMapping("/mark-absent")
    public String markCustomerAbsent(
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            User staff = getLoggedInStaff(authentication);
            BankService bankService = getAssignedService(staff);

            queueService.markCurrentTokenAbsent(bankService.getId());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Customer marked as absent."
            );

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage()
            );
        }

        return "redirect:/staff/dashboard";
    }


    // ALL TOKEN RECORDS WITH DATE AND STATUS FILTERS
    @GetMapping("/token-records")
    public String tokenRecords(
            Authentication authentication,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String date,
            Model model) {

        User staff = getLoggedInStaff(authentication);
        BankService bankService = getAssignedService(staff);

        // Only tokens belonging to this staff member's service
        List<QueueToken> allTokens =
                queueTokenRepository
                        .findByBankService_IdOrderByBookingTimeDesc(
                                bankService.getId()
                        );

        List<QueueToken> filteredTokens = allTokens.stream()
                .filter(token ->
                        status == null
                                || status.isBlank()
                                || "ALL".equalsIgnoreCase(status)
                                || status.equalsIgnoreCase(token.getStatus())
                )
                .filter(token -> {
                    if (date == null || date.isBlank()) {
                        return true;
                    }

                    return token.getBookingTime() != null
                            && token.getBookingTime()
                            .toLocalDate()
                            .equals(LocalDate.parse(date));
                })
                .collect(Collectors.toList());

        model.addAttribute("staff", staff);
        model.addAttribute("bankService", bankService);
        model.addAttribute("tokens", filteredTokens);
        model.addAttribute("selectedStatus",
                status == null ? "ALL" : status);
        model.addAttribute("selectedDate",
                date == null ? "" : date);

        return "staff-token-records";
    }


    // GET LOGGED-IN STAFF
    private User getLoggedInStaff(Authentication authentication) {

        User staff = userRepository.findByEmail(
                authentication.getName()
        ).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Staff account not found."
                )
        );

        if (!"STAFF".equalsIgnoreCase(staff.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only staff members can access this page."
            );
        }

        return staff;
    }


    // GET SERVICE ASSIGNED TO STAFF
    private BankService getAssignedService(User staff) {

        return bankServiceRepository
                .findByAssignedStaff_Id(staff.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No service is assigned to this staff member."
                        )
                );
    }
}