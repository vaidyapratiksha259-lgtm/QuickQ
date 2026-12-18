package com.example.quickq.repository;

import com.example.quickq.model.BankService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BankServiceRepository
        extends JpaRepository<BankService, Long> {

    List<BankService> findByActiveTrue();

    boolean existsByServiceName(String serviceName);

    boolean existsByServiceCode(String serviceCode);

    Optional<BankService> findByAssignedStaff_Id(Long staffId);

}