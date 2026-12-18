package com.example.quickq.service;

import org.springframework.stereotype.Service;

@Service
public class WaitingTimeService {

    public int calculateWaitingTime(
            int customersAhead,
            int averageServiceTime) {

        if (customersAhead < 0 || averageServiceTime < 0) {
            return 0;
        }

        return customersAhead * averageServiceTime;
    }

    public String getWaitingLevel(int waitingTime) {

        if (waitingTime <= 30) {
            return "LOW";
        } else if (waitingTime <= 60) {
            return "MEDIUM";
        } else {
            return "HIGH";
        }
    }
}