package com.example.quickq.service;

import com.example.quickq.model.QueueToken;
import com.example.quickq.repository.QueueTokenRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final QueueTokenRepository queueTokenRepository;

    public ReportService(QueueTokenRepository queueTokenRepository) {
        this.queueTokenRepository = queueTokenRepository;
    }

    public Map<String, Object> getDailyReport(LocalDate date) {

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        long totalTokens =
                queueTokenRepository
                        .countByBookingTimeGreaterThanEqualAndBookingTimeLessThan(
                                start, end);

        long completedTokens =
                queueTokenRepository
                        .countByStatusAndBookingTimeGreaterThanEqualAndBookingTimeLessThan(
                                "COMPLETED", start, end);

        long waitingTokens =
                queueTokenRepository
                        .countByStatusAndBookingTimeGreaterThanEqualAndBookingTimeLessThan(
                                "WAITING", start, end);

        long absentTokens =
                queueTokenRepository
                        .countByStatusAndBookingTimeGreaterThanEqualAndBookingTimeLessThan(
                                "ABSENT", start, end);

        Double averageTime =
                queueTokenRepository.findAverageServiceTimeForDate(start, end);

        List<QueueToken> tokens =
                queueTokenRepository
                        .findByBookingTimeGreaterThanEqualAndBookingTimeLessThanOrderByBookingTimeDesc(
                                start, end);

        Map<String, Object> report = new LinkedHashMap<>();

        report.put("reportDate", date);
        report.put("totalTokens", totalTokens);
        report.put("completedTokens", completedTokens);
        report.put("waitingTokens", waitingTokens);
        report.put("absentTokens", absentTokens);
        report.put("averageServiceTime",
                averageTime == null ? 0 : Math.round(averageTime));
        report.put("tokens", tokens);

        return report;
    }
}