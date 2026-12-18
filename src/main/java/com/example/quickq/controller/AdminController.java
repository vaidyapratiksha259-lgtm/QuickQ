package com.example.quickq.controller;

import com.example.quickq.model.BankService;
import com.example.quickq.model.User;
import com.example.quickq.model.QueueToken;

import com.example.quickq.repository.UserRepository;
import com.example.quickq.repository.BankServiceRepository;
import com.example.quickq.repository.QueueTokenRepository;

import com.example.quickq.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Comparator;
import java.util.stream.Collectors;

@Controller
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BankServiceRepository bankServiceRepository;

    @Autowired
    private QueueTokenRepository queueTokenRepository;

    @Autowired
    private UserService userService;

    // ADMIN DASHBOARD
    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {

        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalServices", bankServiceRepository.count());
        model.addAttribute("totalTokens", queueTokenRepository.count());

        return "admin-dashboard";
    }

    // ADMIN ALL TOKEN RECORDS
    @GetMapping("/admin/tokens")
    public String allTokenRecords(
            @RequestParam(required = false) String serviceId,
            @RequestParam(required = false) String bookingDate,
            @RequestParam(required = false) String status,
            Model model) {

        List<QueueToken> tokens = queueTokenRepository.findAll();

        // FILTER BY SERVICE
        if (serviceId != null && !serviceId.isBlank()) {

            try {
                Long selectedServiceId = Long.parseLong(serviceId);

                tokens = tokens.stream()
                        .filter(token ->
                                token.getBankService() != null
                                        && token.getBankService().getId()
                                        .equals(selectedServiceId))
                        .collect(Collectors.toList());

            } catch (NumberFormatException ignored) {
                serviceId = "";
            }
        }

        // FILTER BY BOOKING DATE
        if (bookingDate != null && !bookingDate.isBlank()) {

            try {
                LocalDate selectedDate = LocalDate.parse(bookingDate);

                tokens = tokens.stream()
                        .filter(token ->
                                token.getBookingTime() != null
                                        && token.getBookingTime().toLocalDate()
                                        .equals(selectedDate))
                        .collect(Collectors.toList());

            } catch (DateTimeParseException ignored) {
                bookingDate = "";
            }
        }

        // FILTER BY STATUS
        if (status != null && !status.isBlank()) {

            String selectedStatus = status.trim().toUpperCase();

            tokens = tokens.stream()
                    .filter(token ->
                            token.getStatus() != null
                                    && token.getStatus().equalsIgnoreCase(selectedStatus))
                    .collect(Collectors.toList());
        }

        // SORT NEWEST RECORD FIRST
        tokens.sort(
                Comparator.comparing(
                        QueueToken::getBookingTime,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        model.addAttribute("tokens", tokens);
        model.addAttribute("services", bankServiceRepository.findAll());

        model.addAttribute("selectedServiceId",
                serviceId == null ? "" : serviceId);

        model.addAttribute("selectedDate",
                bookingDate == null ? "" : bookingDate);

        model.addAttribute("selectedStatus",
                status == null ? "" : status);

        model.addAttribute("totalRecords", tokens.size());

        return "all-token-records";
    }

    // ADD SERVICE PAGE
    @GetMapping("/admin/add-service")
    public String addServicePage() {
        return "add-service";
    }

    // SAVE SERVICE
    @PostMapping("/admin/add-service")
    public String saveService(
            @RequestParam String serviceName,
            @RequestParam String serviceCode,
            @RequestParam Integer averageServiceTime,
            @RequestParam String description,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes) {

        if (averageServiceTime == null || averageServiceTime <= 0) {
            redirectAttributes.addFlashAttribute("error",
                    "Average service time must be greater than zero.");
            return "redirect:/admin/add-service";
        }

        String code = serviceCode.trim().toUpperCase();

        if (bankServiceRepository.existsByServiceCode(code)) {
            redirectAttributes.addFlashAttribute("error",
                    "Service code already exists!");
            return "redirect:/admin/add-service";
        }

        BankService service = new BankService();

        service.setServiceName(serviceName.trim());
        service.setServiceCode(code);
        service.setAverageServiceTime(averageServiceTime);
        service.setDescription(description.trim());
        service.setActive(active);

        bankServiceRepository.save(service);

        redirectAttributes.addFlashAttribute("success",
                "Bank service added successfully!");

        return "redirect:/admin/manage-services";
    }

    // MANAGE SERVICES
    @GetMapping("/admin/manage-services")
    public String manageServices(Model model) {

        model.addAttribute("services", bankServiceRepository.findAll());

        return "manage-services";
    }

    // EDIT SERVICE PAGE
    @GetMapping("/admin/edit-service/{id}")
    public String editServicePage(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        BankService service = bankServiceRepository.findById(id).orElse(null);

        if (service == null) {
            redirectAttributes.addFlashAttribute("error", "Service not found!");
            return "redirect:/admin/manage-services";
        }

        model.addAttribute("service", service);

        return "edit-service";
    }

    // UPDATE SERVICE
    @PostMapping("/admin/update-service")
    public String updateService(
            @RequestParam Long id,
            @RequestParam String serviceName,
            @RequestParam String serviceCode,
            @RequestParam Integer averageServiceTime,
            @RequestParam String description,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes) {

        BankService service = bankServiceRepository.findById(id).orElse(null);

        if (service == null) {
            redirectAttributes.addFlashAttribute("error", "Service not found!");
            return "redirect:/admin/manage-services";
        }

        String updatedCode = serviceCode.trim().toUpperCase();

        if (averageServiceTime == null || averageServiceTime <= 0) {
            redirectAttributes.addFlashAttribute("error",
                    "Average service time must be greater than zero.");
            return "redirect:/admin/edit-service/" + id;
        }

        if (!updatedCode.equals(service.getServiceCode())
                && bankServiceRepository.existsByServiceCode(updatedCode)) {

            redirectAttributes.addFlashAttribute("error",
                    "Service code already exists!");
            return "redirect:/admin/edit-service/" + id;
        }

        service.setServiceName(serviceName.trim());
        service.setServiceCode(updatedCode);
        service.setAverageServiceTime(averageServiceTime);
        service.setDescription(description.trim());
        service.setActive(active);

        bankServiceRepository.save(service);

        redirectAttributes.addFlashAttribute("success",
                "Service updated successfully!");

        return "redirect:/admin/manage-services";
    }

    // ACTIVATE / DEACTIVATE SERVICE
    @PostMapping("/admin/toggle-service-status/{id}")
    public String toggleServiceStatus(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        BankService service = bankServiceRepository.findById(id).orElse(null);

        if (service == null) {
            redirectAttributes.addFlashAttribute("error", "Service not found!");
            return "redirect:/admin/manage-services";
        }

        service.setActive(!service.isActive());

        bankServiceRepository.save(service);

        redirectAttributes.addFlashAttribute("success",
                service.isActive()
                        ? "Service activated successfully!"
                        : "Service deactivated successfully!");

        return "redirect:/admin/manage-services";
    }

    // DELETE SERVICE
    @PostMapping("/admin/delete-service/{id}")
    public String deleteService(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        BankService service = bankServiceRepository.findById(id).orElse(null);

        if (service == null) {
            redirectAttributes.addFlashAttribute("error", "Service not found!");
            return "redirect:/admin/manage-services";
        }

        try {
            bankServiceRepository.delete(service);

            redirectAttributes.addFlashAttribute("success",
                    "Bank service deleted successfully!");

        } catch (DataIntegrityViolationException ex) {

            redirectAttributes.addFlashAttribute("error",
                    "This service has token records. Deactivate it instead of deleting.");
        }

        return "redirect:/admin/manage-services";
    }

    // ADD STAFF PAGE
    @GetMapping("/admin/add-staff")
    public String addStaffPage(Model model) {

        model.addAttribute("services", bankServiceRepository.findByActiveTrue());

        return "add-staff";
    }

    // CREATE STAFF ACCOUNT
    @PostMapping("/admin/add-staff")
    public String saveStaff(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            @RequestParam Long serviceId,
            RedirectAttributes redirectAttributes) {

        if (userService.emailExists(email.trim())) {
            redirectAttributes.addFlashAttribute("error",
                    "Email already registered!");
            return "redirect:/admin/add-staff";
        }

        if (userService.phoneExists(phone.trim())) {
            redirectAttributes.addFlashAttribute("error",
                    "Mobile number already registered!");
            return "redirect:/admin/add-staff";
        }

        if (!password.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error",
                    "Passwords do not match!");
            return "redirect:/admin/add-staff";
        }

        if (password.length() < 8) {
            redirectAttributes.addFlashAttribute("error",
                    "Password must contain at least 8 characters.");
            return "redirect:/admin/add-staff";
        }

        BankService service = bankServiceRepository
                .findById(serviceId).orElse(null);

        if (service == null || !service.isActive()) {
            redirectAttributes.addFlashAttribute("error",
                    "Please select a valid active service.");
            return "redirect:/admin/add-staff";
        }

        if (service.getAssignedStaff() != null) {
            redirectAttributes.addFlashAttribute("error",
                    "This service already has an assigned staff member.");
            return "redirect:/admin/add-staff";
        }

        User staff = new User();

        staff.setName(name.trim());
        staff.setEmail(email.trim());
        staff.setPhone(phone.trim());

        staff.setPassword(password);

        User savedStaff = userService.createStaff(staff);

        service.setAssignedStaff(savedStaff);

        bankServiceRepository.save(service);

        redirectAttributes.addFlashAttribute("success",
                "Staff created and service assigned successfully!");

        return "redirect:/admin/manage-staff";
    }

    // MANAGE STAFF
    @GetMapping("/admin/manage-staff")
    public String manageStaff(Model model) {

        List<User> staffList = userRepository.findByRole("STAFF");

        List<BankService> services = bankServiceRepository.findAll();

        Map<Long, String> staffServiceMap = new HashMap<>();

        for (BankService service : services) {

            if (service.getAssignedStaff() != null) {

                staffServiceMap.put(
                        service.getAssignedStaff().getId(),
                        service.getServiceName()
                );
            }
        }

        model.addAttribute("staffList", staffList);
        model.addAttribute("services", services);
        model.addAttribute("staffServiceMap", staffServiceMap);

        return "manage-staff";
    }

    // EDIT STAFF PAGE
    @GetMapping("/admin/edit-staff/{id}")
    public String editStaffPage(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        User staff = userRepository.findById(id).orElse(null);

        if (staff == null || !"STAFF".equals(staff.getRole())) {
            redirectAttributes.addFlashAttribute("error",
                    "Staff member not found!");
            return "redirect:/admin/manage-staff";
        }

        model.addAttribute("staff", staff);

        model.addAttribute("services",
                bankServiceRepository.findByActiveTrue());

        Long assignedServiceId = null;

        for (BankService service : bankServiceRepository.findAll()) {

            if (service.getAssignedStaff() != null
                    && service.getAssignedStaff().getId().equals(id)) {

                assignedServiceId = service.getId();
                break;
            }
        }

        model.addAttribute("assignedServiceId", assignedServiceId);

        return "edit-staff";
    }

    // UPDATE STAFF
    @PostMapping("/admin/update-staff")
    public String updateStaff(
            @RequestParam Long id,
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam(required = false) Long serviceId,
            RedirectAttributes redirectAttributes) {

        User staff = userRepository.findById(id).orElse(null);

        if (staff == null || !"STAFF".equals(staff.getRole())) {
            redirectAttributes.addFlashAttribute("error",
                    "Staff member not found!");
            return "redirect:/admin/manage-staff";
        }

        String newEmail = email.trim();
        String newPhone = phone.trim();

        if (!newEmail.equals(staff.getEmail())
                && userRepository.existsByEmail(newEmail)) {

            redirectAttributes.addFlashAttribute("error",
                    "Email is already used by another account!");
            return "redirect:/admin/edit-staff/" + id;
        }

        if (!newPhone.equals(staff.getPhone())
                && userRepository.existsByPhone(newPhone)) {

            redirectAttributes.addFlashAttribute("error",
                    "Mobile number is already used by another account!");
            return "redirect:/admin/edit-staff/" + id;
        }

        BankService currentService = null;

        for (BankService service : bankServiceRepository.findAll()) {

            if (service.getAssignedStaff() != null
                    && service.getAssignedStaff().getId().equals(id)) {

                currentService = service;
                break;
            }
        }

        BankService newService = null;

        if (serviceId != null) {

            newService = bankServiceRepository.findById(serviceId).orElse(null);

            if (newService == null || !newService.isActive()) {
                redirectAttributes.addFlashAttribute("error",
                        "Please select a valid active service!");
                return "redirect:/admin/edit-staff/" + id;
            }

            if (newService.getAssignedStaff() != null
                    && !newService.getAssignedStaff().getId().equals(id)) {

                redirectAttributes.addFlashAttribute("error",
                        "This service is already assigned to another staff member.");
                return "redirect:/admin/edit-staff/" + id;
            }
        }

        staff.setName(name.trim());
        staff.setEmail(newEmail);
        staff.setPhone(newPhone);

        userRepository.save(staff);

        if (currentService != null
                && (newService == null
                || !currentService.getId().equals(newService.getId()))) {

            currentService.setAssignedStaff(null);
            bankServiceRepository.save(currentService);
        }

        if (newService != null) {
            newService.setAssignedStaff(staff);
            bankServiceRepository.save(newService);
        }

        redirectAttributes.addFlashAttribute("success",
                "Staff details updated successfully!");

        return "redirect:/admin/manage-staff";
    }

    // DELETE STAFF
    @PostMapping("/admin/delete-staff/{id}")
    public String deleteStaff(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        User staff = userRepository.findById(id).orElse(null);

        if (staff == null || !"STAFF".equals(staff.getRole())) {
            redirectAttributes.addFlashAttribute("error",
                    "Staff member not found!");
            return "redirect:/admin/manage-staff";
        }

        if (!queueTokenRepository
                .findByCustomer_IdOrderByBookingTimeDesc(id).isEmpty()) {

            redirectAttributes.addFlashAttribute("error",
                    "This account has token history. It cannot be deleted safely.");

            return "redirect:/admin/manage-staff";
        }

        try {

            for (BankService service : bankServiceRepository.findAll()) {

                if (service.getAssignedStaff() != null
                        && service.getAssignedStaff().getId().equals(id)) {

                    service.setAssignedStaff(null);
                    bankServiceRepository.save(service);
                }
            }

            userRepository.delete(staff);

            redirectAttributes.addFlashAttribute("success",
                    "Staff account deleted successfully!");

        } catch (DataIntegrityViolationException ex) {

            redirectAttributes.addFlashAttribute("error",
                    "This staff account is linked to existing records and cannot be deleted.");
        }

        return "redirect:/admin/manage-staff";
    }
}