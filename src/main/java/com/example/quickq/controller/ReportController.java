package com.example.quickq.controller;

import com.example.quickq.service.ReportService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/admin/reports")
    public String showReports(
            @RequestParam(required = false) String date,
            Model model) {

        LocalDate selectedDate;

        try {
            selectedDate = (date == null || date.isBlank())
                    ? LocalDate.now()
                    : LocalDate.parse(date);
        } catch (Exception ex) {
            selectedDate = LocalDate.now();
        }

        model.addAllAttributes(
                reportService.getDailyReport(selectedDate)
        );

        return "reports";
    }
}