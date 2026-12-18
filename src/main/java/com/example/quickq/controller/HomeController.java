package com.example.quickq.controller;

import com.example.quickq.model.BankService;
import com.example.quickq.model.QueueToken;
import com.example.quickq.repository.BankServiceRepository;
import com.example.quickq.service.QueueService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    private final BankServiceRepository bankServiceRepository;
    private final QueueService queueService;

    public HomeController(
            BankServiceRepository bankServiceRepository,
            QueueService queueService) {

        this.bankServiceRepository = bankServiceRepository;
        this.queueService = queueService;
    }

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    // PUBLIC LIVE QUEUE PAGE
    @GetMapping("/check-queue")
    public String checkQueue(Model model) {

        List<BankService> services =
                bankServiceRepository.findByActiveTrue();

        List<Map<String, Object>> queueDetails =
                new ArrayList<>();

        for (BankService service : services) {

            QueueToken currentToken =
                    queueService.getCurrentToken(service.getId());

            List<QueueToken> waitingQueue =
                    queueService.getWaitingQueue(service.getId());

            int waitingCount = waitingQueue.size();

            int averageTime =
                    service.getAverageServiceTime() != null
                            ? service.getAverageServiceTime()
                            : 0;

            int estimatedWaitingTime =
                    waitingCount * averageTime;

            Map<String, Object> details =
                    new LinkedHashMap<>();

            details.put("serviceName", service.getServiceName());
            details.put("serviceCode", service.getServiceCode());

            details.put(
                    "currentToken",
                    currentToken != null
                            ? currentToken.getTokenNumber()
                            : "Not Serving"
            );

            details.put("waitingCount", waitingCount);
            details.put("estimatedWaitingTime", estimatedWaitingTime);

            queueDetails.add(details);
        }

        model.addAttribute("queueDetails", queueDetails);

        return "check-queue";
    }
}