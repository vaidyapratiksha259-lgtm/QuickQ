package com.example.quickq.repository;

import com.example.quickq.model.QueueToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QueueTokenRepository
        extends JpaRepository<QueueToken, Long> {

    // Waiting queue of a particular service
    List<QueueToken>
    findByBankService_IdAndStatusOrderByBookingTimeAsc(
            Long serviceId,
            String status
    );

    // Customer tokens
    List<QueueToken>
    findByCustomer_IdOrderByBookingTimeDesc(Long customerId);

    // All tokens of a particular service
    List<QueueToken>
    findByBankService_IdOrderByBookingTimeDesc(Long serviceId);

    // Count all tokens of a service
    long countByBankService_Id(Long serviceId);

    // Find token by token number
    List<QueueToken>
    findByTokenNumberOrderByBookingTimeDesc(String tokenNumber);

    // Currently serving token
    Optional<QueueToken>
    findFirstByBankService_IdAndStatusOrderByServingTimeAsc(
            Long serviceId,
            String status
    );

    // Count tokens by date
    long countByBookingTimeGreaterThanEqualAndBookingTimeLessThan(
            LocalDateTime start,
            LocalDateTime end
    );

    // Count tokens by status and date
    long countByStatusAndBookingTimeGreaterThanEqualAndBookingTimeLessThan(
            String status,
            LocalDateTime start,
            LocalDateTime end
    );

    // Get tokens by date
    List<QueueToken>
    findByBookingTimeGreaterThanEqualAndBookingTimeLessThanOrderByBookingTimeDesc(
            LocalDateTime start,
            LocalDateTime end
    );

    // Get tokens by status and date
    List<QueueToken>
    findByStatusAndBookingTimeGreaterThanEqualAndBookingTimeLessThanOrderByBookingTimeDesc(
            String status,
            LocalDateTime start,
            LocalDateTime end
    );

    // Average service time
    @Query("""
            SELECT AVG(t.bankService.averageServiceTime)
            FROM QueueToken t
            WHERE t.bookingTime >= :start
            AND t.bookingTime < :end
            """)
    Double findAverageServiceTimeForDate(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}