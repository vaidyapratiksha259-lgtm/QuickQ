package com.example.quickq.service;

import com.example.quickq.model.BankService;
import com.example.quickq.model.QueueToken;
import com.example.quickq.model.User;
import com.example.quickq.repository.QueueTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class QueueService {

    private final QueueTokenRepository queueTokenRepository;
    private final WaitingTimeService waitingTimeService;
    private final EmailService emailService;

    public QueueService(
            QueueTokenRepository queueTokenRepository,
            WaitingTimeService waitingTimeService,
            EmailService emailService) {

        this.queueTokenRepository = queueTokenRepository;
        this.waitingTimeService = waitingTimeService;
        this.emailService = emailService;
    }

    // BOOK TOKEN
    @Transactional
    public QueueToken bookToken(User customer, BankService bankService) {

        long totalTokens =
                queueTokenRepository.countByBankService_Id(
                        bankService.getId()
                );

        long nextNumber = totalTokens + 1;

        String tokenNumber = bankService.getServiceCode()
                + "-" + String.format("%02d", nextNumber);

        List<QueueToken> waitingQueue =
                getWaitingQueue(bankService.getId());

        int waitingTime =
                waitingTimeService.calculateWaitingTime(
                        waitingQueue.size(),
                        bankService.getAverageServiceTime()
                );

        QueueToken token = new QueueToken();
        token.setTokenNumber(tokenNumber);
        token.setCustomer(customer);
        token.setBankService(bankService);
        token.setBookingTime(LocalDateTime.now());
        token.setStatus("WAITING");
        token.setWaitingTime(waitingTime);

        QueueToken savedToken = queueTokenRepository.save(token);

        updateWaitingTimes(bankService.getId());

        return savedToken;
    }

    // GET WAITING QUEUE FOR ONE SERVICE
    public List<QueueToken> getWaitingQueue(Long serviceId) {

        return queueTokenRepository
                .findByBankService_IdAndStatusOrderByBookingTimeAsc(
                        serviceId, "WAITING"
                );
    }

    // GET CURRENTLY SERVING TOKEN
    public QueueToken getCurrentToken(Long serviceId) {

        return queueTokenRepository
                .findFirstByBankService_IdAndStatusOrderByServingTimeAsc(
                        serviceId, "CALLED"
                )
                .orElse(null);
    }

    // CALL NEXT CUSTOMER + EMAIL
    @Transactional
    public QueueToken callNextCustomer(Long serviceId) {

        if (getCurrentToken(serviceId) != null) {
            throw new IllegalStateException(
                    "Complete or mark the current customer absent first."
            );
        }

        List<QueueToken> waitingQueue = getWaitingQueue(serviceId);

        if (waitingQueue.isEmpty()) {
            throw new IllegalStateException("No customers are waiting.");
        }

        QueueToken nextToken = waitingQueue.get(0);

        nextToken.setStatus("CALLED");
        nextToken.setServingTime(LocalDateTime.now());

        QueueToken calledToken =
                queueTokenRepository.save(nextToken);

        updateWaitingTimes(serviceId);

        sendCustomerEmail(
                calledToken,
                "QuickQ - Your Turn Has Been Called",
                "Hello " + calledToken.getCustomer().getName()
                        + ",\n\nYour token has been called."
                        + "\nToken Number: " + calledToken.getTokenNumber()
                        + "\nService: "
                        + calledToken.getBankService().getServiceName()
                        + "\n\nPlease be ready and proceed for your service."
                        + "\n\nThank you for using QuickQ."
        );

        return calledToken;
    }

    // COMPLETE CURRENT TOKEN + EMAIL
    @Transactional
    public QueueToken completeCurrentToken(Long serviceId) {

        QueueToken currentToken = getCurrentToken(serviceId);

        if (currentToken == null) {
            throw new IllegalStateException(
                    "No customer is currently being served."
            );
        }

        currentToken.setStatus("COMPLETED");

        QueueToken completed =
                queueTokenRepository.save(currentToken);

        updateWaitingTimes(serviceId);

        sendCustomerEmail(
                completed,
                "QuickQ - Service Completed",
                "Hello " + completed.getCustomer().getName()
                        + ",\n\nYour service has been completed successfully."
                        + "\nToken Number: " + completed.getTokenNumber()
                        + "\nService: "
                        + completed.getBankService().getServiceName()
                        + "\n\nThank you for using QuickQ."
        );

        return completed;
    }

    // MARK CURRENT CUSTOMER ABSENT
    @Transactional
    public QueueToken markCurrentTokenAbsent(Long serviceId) {

        QueueToken currentToken = getCurrentToken(serviceId);

        if (currentToken == null) {
            throw new IllegalStateException(
                    "No current customer to mark absent."
            );
        }

        currentToken.setStatus("ABSENT");

        QueueToken absent =
                queueTokenRepository.save(currentToken);

        updateWaitingTimes(serviceId);

        return absent;
    }

    // CUSTOMER CANCELS OWN WAITING TOKEN
    @Transactional
    public QueueToken cancelWaitingToken(
            Long tokenId,
            Long customerId) {

        QueueToken token = queueTokenRepository.findById(tokenId)
                .orElseThrow(() ->
                        new IllegalStateException("Token not found.")
                );

        if (token.getCustomer() == null
                || !token.getCustomer().getId().equals(customerId)) {

            throw new IllegalStateException(
                    "You are not allowed to cancel this token."
            );
        }

        if (!"WAITING".equals(token.getStatus())) {
            throw new IllegalStateException(
                    "Only waiting tokens can be cancelled."
            );
        }

        token.setStatus("CANCELLED");

        QueueToken cancelled =
                queueTokenRepository.save(token);

        updateWaitingTimes(token.getBankService().getId());

        return cancelled;
    }

    // UPDATE WAITING TIMES FOR SAME SERVICE
    @Transactional
    public void updateWaitingTimes(Long serviceId) {

        List<QueueToken> waitingQueue = getWaitingQueue(serviceId);

        if (waitingQueue.isEmpty()) {
            return;
        }

        BankService bankService =
                waitingQueue.get(0).getBankService();

        int averageTime = bankService.getAverageServiceTime();

        int position = 0;

        for (QueueToken token : waitingQueue) {

            position++;

            token.setQueuePosition(position);

            int waitingTime =
                    waitingTimeService.calculateWaitingTime(
                            position - 1,
                            averageTime
                    );

            token.setWaitingTime(waitingTime);
        }

        queueTokenRepository.saveAll(waitingQueue);
    }

    // GET CUSTOMER TOKENS WITH CURRENT QUEUE POSITION
    @Transactional
    public List<QueueToken> getCustomerTokens(Long customerId) {

        List<QueueToken> tokens =
                queueTokenRepository
                        .findByCustomer_IdOrderByBookingTimeDesc(
                                customerId
                        );

        for (QueueToken token : tokens) {

            if ("WAITING".equals(token.getStatus())) {

                List<QueueToken> waitingQueue =
                        getWaitingQueue(
                                token.getBankService().getId()
                        );

                int position = 0;

                for (QueueToken waitingToken : waitingQueue) {

                    position++;

                    if (waitingToken.getId().equals(token.getId())) {
                        break;
                    }
                }

                if (position > 0) {

                    token.setQueuePosition(position);

                    int waitingTime =
                            waitingTimeService.calculateWaitingTime(
                                    position - 1,
                                    token.getBankService()
                                            .getAverageServiceTime()
                            );

                    token.setWaitingTime(waitingTime);

                } else {
                    token.setQueuePosition(null);
                }

            } else {
                token.setQueuePosition(null);
            }
        }

        return tokens;
    }

    // SEND CUSTOMER EMAIL SAFELY
    private void sendCustomerEmail(
            QueueToken token,
            String subject,
            String message) {

        try {
            User customer = token.getCustomer();

            if (customer == null
                    || customer.getEmail() == null
                    || customer.getEmail().isBlank()) {

                System.err.println(
                        "Customer email unavailable for token: "
                                + token.getTokenNumber()
                );
                return;
            }

            emailService.sendEmail(
                    customer.getEmail(),
                    subject,
                    message
            );

        } catch (Exception e) {
            System.err.println(
                    "Email failed for token "
                            + token.getTokenNumber()
                            + ": " + e.getMessage()
            );
        }
    }

    // FIND TOKEN
    public QueueToken getTokenByNumber(String tokenNumber) {

        List<QueueToken> tokens =
                queueTokenRepository
                        .findByTokenNumberOrderByBookingTimeDesc(
                                tokenNumber
                        );

        if (tokens.isEmpty()) {
            throw new RuntimeException("Token not found");
        }

        return tokens.get(0);
    }
}